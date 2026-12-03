package interface_adapter.sign_in;

import use_case.sign_in.SignInInputBoundary;
import use_case.sign_in.SignInInputData;

/**
 * Turns the sign-in screen's buttons into use case calls. Owner: Shreyas.
 */
public class SignInController {

    private final SignInInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the use case
     */
    public SignInController(SignInInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Signs in to an existing account.
     *
     * @param username the name typed
     * @param password the password typed
     */
    public void signIn(String username, String password) {
        interactor.execute(new SignInInputData(username, password, SignInInputData.Action.SIGN_IN));
    }

    /**
     * Creates an account and signs in to it.
     *
     * @param username the name typed
     * @param password the password typed
     */
    public void createAccount(String username, String password) {
        interactor.execute(new SignInInputData(username, password, SignInInputData.Action.CREATE_ACCOUNT));
    }

    /**
     * Continues without the server.
     *
     * @param username the name typed
     */
    public void continueOffline(String username) {
        interactor.execute(new SignInInputData(username, "", SignInInputData.Action.OFFLINE));
    }
}
