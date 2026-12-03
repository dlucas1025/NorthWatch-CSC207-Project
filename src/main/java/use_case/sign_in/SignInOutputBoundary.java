package use_case.sign_in;

/**
 * How the sign-in use case reports back. Owner: Shreyas.
 */
public interface SignInOutputBoundary {

    /**
     * The user is signed in (or working offline).
     *
     * @param output who, and whether the cloud is used
     */
    void prepareSuccessView(SignInOutputData output);

    /**
     * Signing in did not work; the user stays on the sign-in screen.
     *
     * @param error what went wrong, in words a user understands
     */
    void prepareFailView(String error);
}
