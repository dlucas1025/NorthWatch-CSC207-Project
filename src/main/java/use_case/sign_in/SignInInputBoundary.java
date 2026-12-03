package use_case.sign_in;

/**
 * The sign-in use case, as seen by the controller. Owner: Shreyas.
 */
public interface SignInInputBoundary {

    /**
     * Signs in, creates an account, or continues offline.
     *
     * @param input what the user typed and which button they pressed
     */
    void execute(SignInInputData input);
}
