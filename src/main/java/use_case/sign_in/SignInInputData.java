package use_case.sign_in;

/**
 * What the user asked the sign-in screen to do. Owner: Shreyas.
 *
 * @param username the name typed
 * @param password the password typed (ignored when working offline)
 * @param action   sign in, create an account, or continue offline
 */
public record SignInInputData(String username, String password, Action action) {

    /** The three buttons on the sign-in screen. */
    public enum Action {
        /** Sign in to an existing account; the watchlist syncs to the cloud. */
        SIGN_IN,
        /** Create a new account, then sign in to it. */
        CREATE_ACCOUNT,
        /** Skip the server; the watchlist is kept on this computer only. */
        OFFLINE
    }
}
