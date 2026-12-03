package interface_adapter.save_community;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import data_access.FileWatchlistDataAccessObject;
import data_access.GeocodingDataAccessObject;
import interface_adapter.ViewModel;
import use_case.save_community.SaveCommunityInteractor;

/**
 * Integration test for story 1: controller -> interactor -> presenter -> view model, with the
 * real place search pointed at a local server and the real file store in a temporary folder.
 * Owner: Shreyas.
 */
class SaveCommunityChainTest {

    private HttpServer server;
    private Path file;
    private final ViewModel<SaveCommunityState> viewModel = new ViewModel<>("watchlist");
    private SaveCommunityController controller;

    @BeforeEach
    void setUp() throws IOException {
        final byte[] peguis = resource("peguis.json");
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/search", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, peguis.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(peguis);
            }
        });
        server.start();

        file = Files.createTempDirectory("northwatch-chain").resolve("watchlist.json");
        viewModel.setState(new SaveCommunityState());
        controller = newController();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private SaveCommunityController newController() {
        final GeocodingDataAccessObject search = new GeocodingDataAccessObject(HttpClient.newHttpClient(),
                "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/search");
        final SaveCommunityInteractor interactor = new SaveCommunityInteractor(search,
                new FileWatchlistDataAccessObject(file), new SaveCommunityPresenter(viewModel));
        return new SaveCommunityController(interactor, "shreyas");
    }

    private static byte[] resource(String name) throws IOException {
        try (InputStream in = SaveCommunityChainTest.class.getResourceAsStream("/geocoding/" + name)) {
            return in.readAllBytes();
        }
    }

    @Test
    void searchShowsLabelledCanadianResults() {
        controller.search("Peguis");
        final SaveCommunityState state = viewModel.getState();
        assertEquals(2, state.getSearchResults().size());
        assertEquals("Peguis, MB  (50.08°N, 96.95°W)", state.getSearchLabels().get(0));
        assertEquals("", state.getError());
    }

    @Test
    void savedCommunityIsShownAndSurvivesARestart() {
        controller.search("Peguis");
        controller.save(viewModel.getState().getSearchResults().get(0));
        assertEquals("Saved Peguis.", viewModel.getState().getMessage());
        assertEquals(List.of("Peguis, MB  (50.08°N, 96.95°W)"), viewModel.getState().getWatchlistLabels());

        // Restart: new state, new stack, same file.
        viewModel.setState(new SaveCommunityState());
        newController().load();
        assertEquals(1, viewModel.getState().getWatchlist().size());
    }

    @Test
    void searchServiceDownShowsErrorButWatchlistStillWorks() {
        controller.search("Peguis");
        controller.save(viewModel.getState().getSearchResults().get(0));
        server.stop(0);

        controller.search("Jasper");
        assertTrue(viewModel.getState().getError().startsWith("Search is unavailable"));
        controller.load();
        assertEquals(1, viewModel.getState().getWatchlist().size());
    }
}
