package interface_adapter.sign_in;

/**
 * What the sign-in screen shows. Owner: Shreyas.
 */
public class SignInState {

    private String signedInUser = "";
    private String error = "";

    /**
     * The user who signed in, or empty while nobody has.
     *
     * @return the name
     */
    public String getSignedInUser() {
        return signedInUser;
    }

    public void setSignedInUser(String signedInUser) {
        this.signedInUser = signedInUser;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
