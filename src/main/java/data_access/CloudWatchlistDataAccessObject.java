package data_access;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import entity.Watchlist;
import use_case.save_community.WatchlistDataAccessInterface;
import use_case.shared.DataUnavailableException;
import use_case.sign_in.UserAccountDataAccessInterface;

/**
 * Talks to the course's user-data server: user accounts for signing in, and the watchlist
 * so it follows the user to another computer. Owner: Shreyas.
 *
 * <p>It implements two small interfaces, and each interactor only sees the one it needs:
 * the sign-in use case sees {@link UserAccountDataAccessInterface}, the watchlist use case
 * sees {@link WatchlistDataAccessInterface} (Interface Segregation).</p>
 *
 * <p>The server stores one JSON object called {@code info} per user. The watchlist goes in it
 * under {@value #WATCHLIST_KEY}, in the same format the file store uses
 * ({@link WatchlistJsonMapper}). Any other keys already in {@code info} are kept.</p>
 * <ul>
 *   <li>Look up a user / load: {@code GET /user?username=...}</li>
 *   <li>Create an account: {@code POST /user} with {@code username} and {@code password}</li>
 *   <li>Save: read the current {@code info}, replace the watchlist in it, then
 *       {@code PUT /modifyUserInfo} with {@code username}, {@code password} and {@code info}</li>
 * </ul>
 * <p>Every failure (no URL configured, no internet, not signed in, unexpected reply) becomes a
 * {@link DataUnavailableException}, which {@link FallbackWatchlistDataAccessObject} turns into
 * "use the file instead".</p>
 */
public class CloudWatchlistDataAccessObject implements WatchlistDataAccessInterface,
        UserAccountDataAccessInterface {

    /** This term's course user-data server, used when config.properties does not name one. */
    public static final String DEFAULT_BASE_URL = "https://csc207-20269-vm.teach.cs.toronto.edu";

    /** Key inside the user's info object that holds the watchlist. */
    public static final String WATCHLIST_KEY = "northwatchWatchlist";

    static final String USER_PATH = "/user";
    static final String MODIFY_INFO_PATH = "/modifyUserInfo";

    private static final String USERNAME = "username";
    private static final String PASSWORD = "password";
    private static final String INFO = "info";
    private static final String USER = "user";
    private static final String STATUS_CODE = "status_code";
    private static final String MESSAGE = "message";
    private static final String CONTENT_TYPE = "Content-Type";
    private static final String JSON = "application/json";
    private static final int SUCCESS = 200;
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient client;
    private final String baseUrl;
    private String currentUser = "";
    private String currentPassword = "";

    /**
     * Creates the store.
     *
     * @param baseUrl the course API URL (config.properties: userdata.base.url); blank means "not set up"
     */
    public CloudWatchlistDataAccessObject(String baseUrl) {
        this(HttpClient.newBuilder().connectTimeout(TIMEOUT).build(), baseUrl);
    }

    /**
     * Creates the store with a given HTTP client, e.g. for tests against a local server.
     *
     * @param client  the HTTP client
     * @param baseUrl the course API URL
     */
    public CloudWatchlistDataAccessObject(HttpClient client, String baseUrl) {
        this.client = client;
        this.baseUrl = trimTrailingSlash(baseUrl);
    }

    // ------------------------------------------------------------------
    // Accounts (sign-in use case)
    // ------------------------------------------------------------------

    @Override
    public boolean exists(String username) {
        return isSuccess(getUser(username));
    }

    @Override
    public boolean passwordMatches(String username, String password) {
        final JSONObject reply = getUser(username);
        if (!isSuccess(reply)) {
            return false;
        }
        final JSONObject user = reply.optJSONObject(USER);
        return user != null && password.equals(user.optString(PASSWORD, null));
    }

    @Override
    public void create(String username, String password) {
        final JSONObject body = new JSONObject().put(USERNAME, username).put(PASSWORD, password);
        final HttpRequest request = HttpRequest.newBuilder(URI.create(url(USER_PATH)))
                .timeout(TIMEOUT)
                .header(CONTENT_TYPE, JSON)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        requireSuccess(send(request));
    }

    @Override
    public void setCurrentUser(String username, String password) {
        currentUser = username == null ? "" : username;
        currentPassword = password == null ? "" : password;
    }

    // ------------------------------------------------------------------
    // Watchlist (save-community use case)
    // ------------------------------------------------------------------

    @Override
    public Watchlist load(String owner) {
        return watchlistFrom(owner, infoFrom(requireSuccess(getUser(owner))));
    }

    @Override
    public void save(Watchlist watchlist) {
        final String owner = watchlist.getOwner();
        if (currentPassword.isBlank() || !owner.equals(currentUser)) {
            throw new DataUnavailableException("not signed in to the cloud as " + owner);
        }
        final JSONObject info = infoFrom(requireSuccess(getUser(owner)));
        info.put(WATCHLIST_KEY, WatchlistJsonMapper.toJson(watchlist));
        final JSONObject body = new JSONObject()
                .put(USERNAME, owner)
                .put(PASSWORD, currentPassword)
                .put(INFO, info);
        final HttpRequest request = HttpRequest.newBuilder(URI.create(url(MODIFY_INFO_PATH)))
                .timeout(TIMEOUT)
                .header(CONTENT_TYPE, JSON)
                .PUT(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        requireSuccess(send(request));
    }

    // ------------------------------------------------------------------
    // HTTP and parsing
    // ------------------------------------------------------------------

    private JSONObject getUser(String username) {
        final String url = url(USER_PATH) + "?" + USERNAME + "=" + URLEncoder.encode(username, StandardCharsets.UTF_8);
        return send(HttpRequest.newBuilder(URI.create(url)).timeout(TIMEOUT).GET().build());
    }

    private String url(String path) {
        if (baseUrl.isBlank()) {
            throw new DataUnavailableException("cloud sync is not set up (userdata.base.url is empty)");
        }
        return baseUrl + path;
    }

    /**
     * Sends a request and parses the reply. Error replies are returned, not thrown, so callers
     * can tell "no such user" apart from "no internet".
     *
     * @param request the request
     * @return the parsed reply
     */
    private JSONObject send(HttpRequest request) {
        try {
            final HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return parseReply(response.statusCode(), response.body());
        } catch (IOException | IllegalArgumentException ex) {
            throw new DataUnavailableException("cannot reach the cloud server", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new DataUnavailableException("cloud request was interrupted", ex);
        }
    }

    /**
     * Turns a raw reply into JSON and makes sure it has a {@code status_code}
     * (taken from the HTTP status if the server left it out).
     *
     * @param httpStatus the HTTP status code
     * @param body       the reply body
     * @return the reply as JSON
     * @throws DataUnavailableException if the reply is not JSON
     */
    static JSONObject parseReply(int httpStatus, String body) {
        final JSONObject root;
        try {
            root = new JSONObject(body);
        } catch (JSONException ex) {
            throw new DataUnavailableException("cloud server sent an unexpected reply (HTTP " + httpStatus + ")", ex);
        }
        if (httpStatus != SUCCESS) {
            root.put(STATUS_CODE, httpStatus);
        } else if (!root.has(STATUS_CODE)) {
            root.put(STATUS_CODE, SUCCESS);
        }
        return root;
    }

    private static boolean isSuccess(JSONObject reply) {
        return reply.optInt(STATUS_CODE, SUCCESS) == SUCCESS;
    }

    /**
     * Fails with the server's own message if a reply is an error.
     *
     * @param reply the parsed reply
     * @return the same reply, for chaining
     * @throws DataUnavailableException if the reply reports an error
     */
    static JSONObject requireSuccess(JSONObject reply) {
        if (!isSuccess(reply)) {
            throw new DataUnavailableException("cloud server said: "
                    + reply.optString(MESSAGE, "error " + reply.optInt(STATUS_CODE, 0)));
        }
        return reply;
    }

    /**
     * Pulls the info object out of a {@code GET /user} reply.
     *
     * @param reply the parsed reply
     * @return the info object, or an empty one if the user has no info yet
     * @throws DataUnavailableException if the reply has no user in it
     */
    static JSONObject infoFrom(JSONObject reply) {
        final JSONObject user = reply.optJSONObject(USER);
        if (user == null) {
            throw new DataUnavailableException("cloud server reply has no user in it");
        }
        final JSONObject info = user.optJSONObject(INFO);
        if (info == null) {
            return new JSONObject();
        }
        return info;
    }

    /**
     * Reads the watchlist out of a user's info object.
     *
     * @param owner the user
     * @param info  the info object
     * @return the watchlist, or an empty one if none has been saved yet
     * @throws DataUnavailableException if the saved watchlist is damaged
     */
    static Watchlist watchlistFrom(String owner, JSONObject info) {
        final JSONArray saved = info.optJSONArray(WATCHLIST_KEY);
        if (saved == null) {
            return new Watchlist(owner);
        }
        try {
            return WatchlistJsonMapper.fromJson(owner, saved);
        } catch (JSONException | IllegalArgumentException ex) {
            throw new DataUnavailableException("the watchlist saved in the cloud is damaged", ex);
        }
    }

    private static String trimTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        final String trimmed = url.trim();
        if (trimmed.endsWith("/")) {
            return trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
