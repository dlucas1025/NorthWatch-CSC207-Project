package interface_adapter.sign_in;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import interface_adapter.ViewModel;
import interface_adapter.save_community.SaveCommunityState;
import use_case.sign_in.SignInOutputData;

/**
 * Tests that the sign-in presenter updates both screens. Owner: Shreyas.
 */
class SignInPresenterTest {

    private final ViewModel<SignInState> signInViewModel = new ViewModel<>("sign in");
    private final ViewModel<SaveCommunityState> watchlistViewModel = new ViewModel<>("watchlist");
    private final SignInPresenter presenter = new SignInPresenter(signInViewModel, watchlistViewModel);

    SignInPresenterTest() {
        signInViewModel.setState(new SignInState());
        watchlistViewModel.setState(new SaveCommunityState());
    }

    @Test
    void onlineSignInShowsCloudSyncOnTheWatchlist() {
        presenter.prepareSuccessView(new SignInOutputData("shreyas", true));
        assertEquals("shreyas", signInViewModel.getState().getSignedInUser());
        assertEquals("Signed in as shreyas · synced to the cloud", watchlistViewModel.getState().getAccount());
    }

    @Test
    void offlineSignInSaysSavedOnThisComputer() {
        presenter.prepareSuccessView(new SignInOutputData("shreyas", false));
        assertEquals("Working offline as shreyas · saved on this computer only",
                watchlistViewModel.getState().getAccount());
    }

    @Test
    void failureShowsErrorAndKeepsDialogOpen() {
        presenter.prepareFailView("Wrong username or password.");
        assertEquals("Wrong username or password.", signInViewModel.getState().getError());
        assertEquals("", signInViewModel.getState().getSignedInUser());
    }

    @Test
    void successClearsAnEarlierError() {
        presenter.prepareFailView("Wrong username or password.");
        presenter.prepareSuccessView(new SignInOutputData("shreyas", true));
        assertEquals("", signInViewModel.getState().getError());
    }
}
