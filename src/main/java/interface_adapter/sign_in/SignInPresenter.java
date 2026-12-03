package interface_adapter.sign_in;

import interface_adapter.ViewModel;
import interface_adapter.save_community.SaveCommunityState;
import use_case.sign_in.SignInOutputBoundary;
import use_case.sign_in.SignInOutputData;

/**
 * Updates the sign-in screen, and tells the watchlist screen who is signed in. Owner: Shreyas.
 *
 * <p>Like the login presenter in the ca-login starter, a successful sign-in also writes into
 * the next screen's state, here the account line at the top of the watchlist.</p>
 */
public class SignInPresenter implements SignInOutputBoundary {

    private final ViewModel<SignInState> signInViewModel;
    private final ViewModel<SaveCommunityState> watchlistViewModel;

    /**
     * Creates the presenter.
     *
     * @param signInViewModel    the sign-in screen's view model
     * @param watchlistViewModel the watchlist screen's view model
     */
    public SignInPresenter(ViewModel<SignInState> signInViewModel,
                           ViewModel<SaveCommunityState> watchlistViewModel) {
        this.signInViewModel = signInViewModel;
        this.watchlistViewModel = watchlistViewModel;
    }

    @Override
    public void prepareSuccessView(SignInOutputData output) {
        watchlistViewModel.getState().setAccount(accountLine(output));
        watchlistViewModel.firePropertyChange();

        final SignInState state = signInViewModel.getState();
        state.setSignedInUser(output.username());
        state.setError("");
        signInViewModel.firePropertyChange();
    }

    @Override
    public void prepareFailView(String error) {
        signInViewModel.getState().setError(error);
        signInViewModel.firePropertyChange();
    }

    /**
     * The line shown above the watchlist, e.g. "Signed in as shreyas · synced to the cloud".
     *
     * @param output the sign-in result
     * @return the text
     */
    static String accountLine(SignInOutputData output) {
        if (output.online()) {
            return "Signed in as " + output.username() + " · synced to the cloud";
        }
        return "Working offline as " + output.username() + " · saved on this computer only";
    }
}
