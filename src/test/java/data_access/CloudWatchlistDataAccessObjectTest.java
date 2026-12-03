package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import entity.Community;
import entity.Watchlist;
import use_case.shared.DataUnavailableException;

/**
 * Tests the cloud store against a tiny fake of the course user-data server that runs on
 * this computer, so no internet is needed. Owner: Shreyas.
 */
class CloudWatchlistDataAccessObjectTest {

    private static final String OWNER = "shreyas";
    private static final String PASSWORD = "secret";

    private final Community peguis = new Community("peguis-fn-mb", "Peguis First Nation", "MB", 51.33, -97.57);
    private final Community jasper = new Community("jasper-ab", "Jasper", "AB", 52.87, -118.08);

    private FakeUserServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = new FakeUserServer();
        server.addUser(OWNER, PASSWORD);
    }

    @AfterEach
    void stopServer() {
        server.stop();
    }

    private CloudWatchlistDataAccessObject store(String password) {
        final CloudWatchlistDataAccessObject store = new CloudWatchlistDataAccessObject(server.url());
        store.setCurrentUser(OWNER, password);
        return store;
    }

    // ---------------- accounts ----------------

    @Test
    void existsTellsTakenNamesApart() {
        final CloudWatchlistDataAccessObject store = store(PASSWORD);
        assertTrue(store.exists(OWNER));
        assertFalse(store.exists("nobody"));
    }

    @Test
    void passwordMatchesOnlyTheRightPassword() {
        final CloudWatchlistDataAccessObject store = store(PASSWORD);
        assertTrue(store.passwordMatches(OWNER, PASSWORD));
        assertFalse(store.passwordMatches(OWNER, "wrong"));
        assertFalse(store.passwordMatches("nobody", PASSWORD));
    }

    @Test
    void createdAccountCanSignInAndSave() {
        final CloudWatchlistDataAccessObject store = new CloudWatchlistDataAccessObject(server.url());
        store.create("lucas", "pw2");
        assertTrue(store.passwordMatches("lucas", "pw2"));

        store.setCurrentUser("lucas", "pw2");
        final Watchlist watchlist = new Watchlist("lucas");
        watchlist.add(jasper);
        store.save(watchlist);
        assertEquals(List.of(jasper), store.load("lucas").getCommunities());
    }

    @Test
    void creatingATakenNameIsUnavailable() {
        assertThrows(DataUnavailableException.class, () -> store(PASSWORD).create(OWNER, "x"));
    }

    @Test
    void cannotSaveSomeoneElsesWatchlist() {
        server.addUser("lucas", "pw2");
        assertThrows(DataUnavailableException.class, () -> store(PASSWORD).save(new Watchlist("lucas")));
    }

    // ---------------- load ----------------

    @Test
    void newUserHasEmptyWatchlist() {
        final Watchlist loaded = store(PASSWORD).load(OWNER);
        assertEquals(OWNER, loaded.getOwner());
        assertTrue(loaded.getCommunities().isEmpty());
    }

    @Test
    void unknownUserIsUnavailable() {
        assertThrows(DataUnavailableException.class, () -> store(PASSWORD).load("nobody"));
    }

    // ---------------- save ----------------

    @Test
    void savedWatchlistCanBeLoadedOnAnotherComputer() {
        final Watchlist watchlist = new Watchlist(OWNER);
        watchlist.add(peguis);
        watchlist.add(jasper);
        store(PASSWORD).save(watchlist);

        // A brand-new store object, like the app on a second computer.
        final Watchlist loaded = store(PASSWORD).load(OWNER);
        assertEquals(List.of(peguis, jasper), loaded.getCommunities());
    }

    @Test
    void saveKeepsOtherDataInTheUsersInfo() {
        server.info.get(OWNER).put("favouriteColour", "green");
        store(PASSWORD).save(new Watchlist(OWNER));
        assertEquals("green", server.info.get(OWNER).getString("favouriteColour"));
        assertTrue(server.info.get(OWNER).has(CloudWatchlistDataAccessObject.WATCHLIST_KEY));
    }

    @Test
    void wrongPasswordIsUnavailableAndChangesNothing() {
        final Watchlist watchlist = new Watchlist(OWNER);
        watchlist.add(peguis);
        final DataUnavailableException ex = assertThrows(DataUnavailableException.class,
                () -> store("wrong").save(watchlist));
        assertTrue(ex.getMessage().contains("Incorrect password"));
        assertTrue(store(PASSWORD).load(OWNER).getCommunities().isEmpty());
    }

    @Test
    void saveWithoutPasswordIsUnavailable() {
        assertThrows(DataUnavailableException.class, () -> store("").save(new Watchlist(OWNER)));
    }

    // ---------------- not set up / offline ----------------

    @Test
    void blankUrlMeansNotSetUp() {
        final CloudWatchlistDataAccessObject store = new CloudWatchlistDataAccessObject("  ");
        store.setCurrentUser(OWNER, PASSWORD);
        assertThrows(DataUnavailableException.class, () -> store.load(OWNER));
        assertThrows(DataUnavailableException.class, () -> store.passwordMatches(OWNER, PASSWORD));
        assertThrows(DataUnavailableException.class, () -> store.save(new Watchlist(OWNER)));
    }

    @Test
    void unreachableServerIsUnavailable() {
        final String url = server.url();
        server.stop();
        assertThrows(DataUnavailableException.class, () -> new CloudWatchlistDataAccessObject(url).load(OWNER));
    }

    // ---------------- parsing ----------------

    @Test
    void errorStatusInsideA200ReplyIsUnavailable() {
        final DataUnavailableException ex = assertThrows(DataUnavailableException.class,
                () -> CloudWatchlistDataAccessObject.requireSuccess(CloudWatchlistDataAccessObject.parseReply(200,
                        "{\"status_code\": 400, \"message\": \"bad request\"}")));
        assertTrue(ex.getMessage().contains("bad request"));
    }

    @Test
    void httpErrorWithJsonBodyIsAnError() {
        assertThrows(DataUnavailableException.class, () -> CloudWatchlistDataAccessObject.requireSuccess(
                CloudWatchlistDataAccessObject.parseReply(500, "{\"message\": \"server error\"}")));
    }

    @Test
    void nonJsonReplyIsUnavailable() {
        assertThrows(DataUnavailableException.class,
                () -> CloudWatchlistDataAccessObject.parseReply(502, "<html>Bad Gateway</html>"));
    }

    @Test
    void damagedWatchlistIsUnavailable() {
        final JSONObject info = new JSONObject(
                "{\"" + CloudWatchlistDataAccessObject.WATCHLIST_KEY + "\": [{\"id\": \"x\"}]}");
        assertThrows(DataUnavailableException.class,
                () -> CloudWatchlistDataAccessObject.watchlistFrom(OWNER, info));
    }

    @Test
    void missingInfoMeansEmptyWatchlist() {
        final JSONObject reply = new JSONObject("{\"status_code\": 200, \"user\": {\"username\": \"shreyas\"}}");
        final JSONObject info = CloudWatchlistDataAccessObject.infoFrom(reply);
        assertTrue(CloudWatchlistDataAccessObject.watchlistFrom(OWNER, info).getCommunities().isEmpty());
    }

    /**
     * Behaves like the course server for the two endpoints the store uses.
     */
    private static final class FakeUserServer {

        private final HttpServer http;
        private final Map<String, String> passwords = new HashMap<>();
        private final Map<String, JSONObject> info = new HashMap<>();

        FakeUserServer() throws IOException {
            http = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            http.createContext(CloudWatchlistDataAccessObject.USER_PATH, this::user);
            http.createContext(CloudWatchlistDataAccessObject.MODIFY_INFO_PATH, this::modifyInfo);
            http.start();
        }

        String url() {
            return "http://127.0.0.1:" + http.getAddress().getPort();
        }

        void stop() {
            http.stop(0);
        }

        void addUser(String username, String password) {
            passwords.put(username, password);
            info.put(username, new JSONObject());
        }

        private void user(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())) {
                createUser(exchange);
            }
            else {
                getUser(exchange);
            }
        }

        private void createUser(HttpExchange exchange) throws IOException {
            final JSONObject body = new JSONObject(
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            final String username = body.getString("username");
            if (passwords.containsKey(username)) {
                reply(exchange, new JSONObject().put("status_code", 500).put("message", "User already exists"));
                return;
            }
            addUser(username, body.getString("password"));
            reply(exchange, new JSONObject().put("status_code", 200).put("message", "User created"));
        }

        private void getUser(HttpExchange exchange) throws IOException {
            final String query = exchange.getRequestURI().getQuery();
            final String username = query.substring(query.indexOf('=') + 1);
            if (!passwords.containsKey(username)) {
                reply(exchange, new JSONObject().put("status_code", 404).put("message", "User not found"));
                return;
            }
            final JSONObject user = new JSONObject()
                    .put("username", username)
                    .put("password", passwords.get(username))
                    .put("info", new JSONObject(info.get(username).toString()));
            reply(exchange, new JSONObject().put("status_code", 200).put("user", user));
        }

        private void modifyInfo(HttpExchange exchange) throws IOException {
            final JSONObject body = new JSONObject(
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            final String username = body.getString("username");
            if (!body.getString("password").equals(passwords.get(username))) {
                reply(exchange, new JSONObject().put("status_code", 401).put("message", "Incorrect password"));
                return;
            }
            info.put(username, body.getJSONObject("info"));
            reply(exchange, new JSONObject().put("status_code", 200).put("message", "Info updated"));
        }

        private static void reply(HttpExchange exchange, JSONObject json) throws IOException {
            final byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }
    }
}
