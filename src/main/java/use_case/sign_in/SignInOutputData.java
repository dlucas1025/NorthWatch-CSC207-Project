package use_case.sign_in;

/**
 * The result of a successful sign-in. Owner: Shreyas.
 *
 * @param username the signed-in user
 * @param online   true if the watchlist will sync to the cloud
 */
public record SignInOutputData(String username, boolean online) {
}
