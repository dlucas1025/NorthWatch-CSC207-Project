package use_case.sign_in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import use_case.shared.DataUnavailableException;

/**
 * Sign-in interactor tests. Owner: Shreyas. No server or GUI: accounts are kept in a map.
 */
class SignInInteractorTest {

    private final FakeAccounts accounts = new FakeAccounts();
    private final RecordingPresenter presenter = new RecordingPresenter();
    private final SignInInteractor interactor = new SignInInteractor(accounts, presenter);

    private void run(String username, String password, SignInInputData.Action action) {
        interactor.execute(new SignInInputData(username, password, action));
    }

    // ---------------- sign in ----------------

    @Test
    void rightPasswordSignsInOnline() {
        accounts.passwords.put("shreyas", "pw");
        run("  shreyas ", "pw", SignInInputData.Action.SIGN_IN);
        assertEquals(new SignInOutputData("shreyas", true), presenter.success);
        assertEquals("shreyas", accounts.currentUser);
        assertEquals("pw", accounts.currentPassword);
    }

    @Test
    void wrongPasswordIsRejected() {
        accounts.passwords.put("shreyas", "pw");
        run("shreyas", "nope", SignInInputData.Action.SIGN_IN);
        assertNull(presenter.success);
        assertEquals("Wrong password for \"shreyas\".", presenter.error);
        assertNull(accounts.currentUser);
    }

    @Test
    void unknownUserIsToldToCreateAnAccount() {
        run("ghost", "pw", SignInInputData.Action.SIGN_IN);
        assertTrue(presenter.error.startsWith("No account named \"ghost\""));
        assertTrue(presenter.error.contains("Create account"));
    }

    @Test
    void usernamesAreCaseSensitive() {
        accounts.passwords.put("ShreyasShastry1479", "pw");
        run("shreyasshastry1479", "pw", SignInInputData.Action.SIGN_IN);
        assertTrue(presenter.error.startsWith("No account named"));
    }

    @Test
    void serverDownSuggestsOffline() {
        accounts.offline = true;
        run("shreyas", "pw", SignInInputData.Action.SIGN_IN);
        assertTrue(presenter.error.startsWith("Cannot reach the sign-in server"));
        assertTrue(presenter.error.contains("continue offline"));
    }

    // ---------------- create account ----------------

    @Test
    void newAccountIsCreatedAndSignedIn() {
        run("lucas", "pw2", SignInInputData.Action.CREATE_ACCOUNT);
        assertEquals("pw2", accounts.passwords.get("lucas"));
        assertEquals(new SignInOutputData("lucas", true), presenter.success);
        assertEquals("lucas", accounts.currentUser);
    }

    @Test
    void takenUsernameIsRejected() {
        accounts.passwords.put("shreyas", "pw");
        run("shreyas", "other", SignInInputData.Action.CREATE_ACCOUNT);
        assertTrue(presenter.error.contains("is taken"));
        assertEquals("pw", accounts.passwords.get("shreyas"));
    }

    // ---------------- offline ----------------

    @Test
    void offlineAlwaysWorksAndClearsThePassword() {
        accounts.offline = true;
        run("shreyas", "ignored", SignInInputData.Action.OFFLINE);
        assertEquals(new SignInOutputData("shreyas", false), presenter.success);
        assertEquals("", accounts.currentPassword);
    }

    // ---------------- input checks ----------------

    @Test
    void blankUsernameIsRejectedWithoutCallingTheServer() {
        run("   ", "pw", SignInInputData.Action.SIGN_IN);
        assertEquals("Enter a username.", presenter.error);
        assertFalse(accounts.called);
    }

    @Test
    void blankPasswordIsRejectedWithoutCallingTheServer() {
        run("shreyas", "", SignInInputData.Action.CREATE_ACCOUNT);
        assertEquals("Enter a password.", presenter.error);
        assertFalse(accounts.called);
    }

    /** Accounts in a map; can pretend the server is down. */
    private static final class FakeAccounts implements UserAccountDataAccessInterface {

        private final Map<String, String> passwords = new HashMap<>();
        private boolean offline;
        private boolean called;
        private String currentUser;
        private String currentPassword;

        private void call() {
            called = true;
            if (offline) {
                throw new DataUnavailableException("offline");
            }
        }

        @Override
        public boolean exists(String username) {
            call();
            return passwords.containsKey(username);
        }

        @Override
        public boolean passwordMatches(String username, String password) {
            call();
            return password.equals(passwords.get(username));
        }

        @Override
        public void create(String username, String password) {
            call();
            passwords.put(username, password);
        }

        @Override
        public void setCurrentUser(String username, String password) {
            currentUser = username;
            currentPassword = password;
        }
    }

    /** Remembers what the interactor reported. */
    private static final class RecordingPresenter implements SignInOutputBoundary {

        private SignInOutputData success;
        private String error;

        @Override
        public void prepareSuccessView(SignInOutputData output) {
            success = output;
        }

        @Override
        public void prepareFailView(String message) {
            error = message;
        }
    }
}
