package use_case.sign_in;

import use_case.shared.DataUnavailableException;

/**
 * Signs the user in before the watchlist loads. Owner: Shreyas.
 *
 * <p>Three ways in: sign in to an existing account, create one, or continue offline. Offline
 * always works, so the app is usable without the server; the watchlist is then kept on this
 * computer only.</p>
 */
public class SignInInteractor implements SignInInputBoundary {

    private final UserAccountDataAccessInterface accounts;
    private final SignInOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param accounts  where accounts are kept
     * @param presenter where results go
     */
    public SignInInteractor(UserAccountDataAccessInterface accounts, SignInOutputBoundary presenter) {
        this.accounts = accounts;
        this.presenter = presenter;
    }

    @Override
    public void execute(SignInInputData input) {
        final String username = input.username() == null ? "" : input.username().trim();
        final String password = input.password() == null ? "" : input.password();
        if (username.isEmpty()) {
            presenter.prepareFailView("Enter a username.");
            return;
        }
        if (input.action() == SignInInputData.Action.OFFLINE) {
            accounts.setCurrentUser(username, "");
            presenter.prepareSuccessView(new SignInOutputData(username, false));
            return;
        }
        if (password.isEmpty()) {
            presenter.prepareFailView("Enter a password.");
            return;
        }
        try {
            if (input.action() == SignInInputData.Action.CREATE_ACCOUNT) {
                createAccount(username, password);
            } else {
                signIn(username, password);
            }
        } catch (DataUnavailableException ex) {
            presenter.prepareFailView("Cannot reach the sign-in server (" + ex.getMessage()
                    + "). Try again, or continue offline.");
        }
    }

    private void signIn(String username, String password) {
        if (!accounts.exists(username)) {
            presenter.prepareFailView("No account named \"" + username + "\". Usernames are case-sensitive; "
                    + "click Create account to make one.");
            return;
        }
        if (!accounts.passwordMatches(username, password)) {
            presenter.prepareFailView("Wrong password for \"" + username + "\".");
            return;
        }
        accounts.setCurrentUser(username, password);
        presenter.prepareSuccessView(new SignInOutputData(username, true));
    }

    private void createAccount(String username, String password) {
        if (accounts.exists(username)) {
            presenter.prepareFailView("The username \"" + username + "\" is taken. Pick another, or sign in.");
            return;
        }
        accounts.create(username, password);
        accounts.setCurrentUser(username, password);
        presenter.prepareSuccessView(new SignInOutputData(username, true));
    }
}
