package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import data_access.CloudWatchlistDataAccessObject;
import data_access.FallbackWatchlistDataAccessObject;
import data_access.FileWatchlistDataAccessObject;
import data_access.GeocodingDataAccessObject;
import entity.Watchlist;
import interface_adapter.ViewModel;
import interface_adapter.save_community.SaveCommunityController;
import interface_adapter.save_community.SaveCommunityPresenter;
import interface_adapter.save_community.SaveCommunityState;
import use_case.save_community.SaveCommunityInteractor;

/**
 * End-to-end test for story 1: the real watchlist screen and the full stack, wired like
 * AppBuilder but with place search pointed at a local server and no cloud URL, so the
 * offline fallback to the file is used. No window is opened, so it runs in CI. Owner: Shreyas.
 */
class WatchlistViewEndToEndTest {

    private static final long TIMEOUT_MS = 5000;

    private HttpServer server;
    private Path file;
    private WatchlistView view;

    @BeforeEach
    void setUp() throws IOException {
        final byte[] peguis;
        try (InputStream in = getClass().getResourceAsStream("/geocoding/peguis.json")) {
            peguis = in.readAllBytes();
        }
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/search", exchange -> {
            exchange.sendResponseHeaders(200, peguis.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(peguis);
            }
        });
        server.start();
        file = Files.createTempDirectory("northwatch-e2e").resolve("watchlist.json");

        final ViewModel<SaveCommunityState> viewModel = new ViewModel<>("watchlist");
        viewModel.setState(new SaveCommunityState());
        view = new WatchlistView(viewModel);
        final FallbackWatchlistDataAccessObject store = new FallbackWatchlistDataAccessObject(
                new CloudWatchlistDataAccessObject(""), new FileWatchlistDataAccessObject(file));
        final SaveCommunityInteractor interactor = new SaveCommunityInteractor(
                new GeocodingDataAccessObject(HttpClient.newHttpClient(),
                        "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/search"),
                store, new SaveCommunityPresenter(viewModel));
        view.setController(new SaveCommunityController(interactor, "shreyas"));
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void userSearchesPicksAPlaceAndSavesIt() throws Exception {
        final JList<?> results = find("resultsList", JList.class);
        final JList<?> watchlist = find("watchlistList", JList.class);

        onEdt(() -> {
            find("searchField", JTextField.class).setText("Peguis");
            find("searchButton", JButton.class).doClick();
        });
        // Wait for the results and for the buttons to be enabled again after the background call.
        final JButton save = find("saveButton", JButton.class);
        waitUntil(() -> results.getModel().getSize() == 2 && save.isEnabled());

        onEdt(() -> {
            results.setSelectedIndex(0);
            save.doClick();
        });
        waitUntil(() -> watchlist.getModel().getSize() == 1);

        assertEquals("Peguis, MB  (50.08°N, 96.95°W)", watchlist.getModel().getElementAt(0));
        waitUntil(() -> "Saved Peguis.".equals(find("messageLabel", JLabel.class).getText()));
        final Watchlist saved = new FileWatchlistDataAccessObject(file).load("shreyas");
        assertEquals("Peguis", saved.getCommunities().get(0).name());
    }

    @Test
    void savingWithoutPickingAResultAsksTheUserToPick() throws Exception {
        onEdt(() -> find("saveButton", JButton.class).doClick());
        waitUntil(() -> find("messageLabel", JLabel.class).getText().startsWith("Pick a place"));
        assertTrue(Files.notExists(file));
    }

    // ---------------- helpers ----------------

    private <T extends Component> T find(String name, Class<T> type) {
        final Component found = find(view, name);
        if (found == null) {
            throw new AssertionError("no component named " + name);
        }
        return type.cast(found);
    }

    private static Component find(Container parent, String name) {
        for (Component child : parent.getComponents()) {
            if (name.equals(child.getName())) {
                return child;
            }
            if (child instanceof Container container) {
                final Component inside = find(container, name);
                if (inside != null) {
                    return inside;
                }
            }
        }
        return null;
    }

    private static void onEdt(Runnable action) throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(action);
    }

    /**
     * Waits for background work and screen updates, failing after a few seconds.
     *
     * @param condition what should become true
     */
    private static void waitUntil(BooleanSupplier condition) throws Exception {
        final long deadline = System.currentTimeMillis() + TIMEOUT_MS;
        while (System.currentTimeMillis() < deadline) {
            final boolean[] done = new boolean[1];
            onEdt(() -> done[0] = condition.getAsBoolean());
            if (done[0]) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("timed out waiting for the screen to update");
    }
}
