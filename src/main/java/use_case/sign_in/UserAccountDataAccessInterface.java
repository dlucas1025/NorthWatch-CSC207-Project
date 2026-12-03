package use_case.sign_in;

import use_case.shared.DataUnavailableException;

/**
 * User accounts on the server that keeps watchlists in the cloud. Owner: Shreyas.
 *
 * <p>Only the sign-in use case sees this interface; the watchlist use case sees
 * {@code WatchlistDataAccessInterface} instead (Interface Segregation).</p>
 */
public interface UserAccountDataAccessInterface {

    /**
     * Whether an account exists.
     *
     * @param username the name to check
     * @return true if the name is taken
     * @throws DataUnavailableException if the server cannot be reached
     */
    boolean exists(String username);

    /**
     * Checks a password.
     *
     * @param username the account
     * @param password the password typed
     * @return true if the account exists and the password is right
     * @throws DataUnavailableException if the server cannot be reached
     */
    boolean passwordMatches(String username, String password);

    /**
     * Creates an account.
     *
     * @param username the new name
     * @param password the new password
     * @throws DataUnavailableException if the server cannot be reached or refuses
     */
    void create(String username, String password);

    /**
     * Remembers who is signed in, so later watchlist saves are made as that user.
     * A blank password means "offline": nothing will be saved to the cloud.
     *
     * @param username the user
     * @param password their password, or blank when working offline
     */
    void setCurrentUser(String username, String password);
}
