package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;

import interface_adapter.ViewModel;
import interface_adapter.sign_in.SignInController;
import interface_adapter.sign_in.SignInState;

/**
 * The window shown before NorthWatch opens: sign in, create an account, or continue offline.
 * Owner: Shreyas.
 *
 * <p>It is modal, so {@link #showAndWait()} returns only once someone is signed in. Server calls
 * run in a {@link SwingWorker} so the window never freezes; the view only shows what the
 * presenter wrote into {@link SignInState}.</p>
 */
public class SignInDialog extends JDialog implements PropertyChangeListener {

    private static final int FIELD_COLUMNS = 18;
    private static final int GAP = 6;
    private static final int WIDTH = 520;

    private final ViewModel<SignInState> viewModel;
    private final SignInController controller;
    private final JTextField usernameField = new JTextField(FIELD_COLUMNS);
    private final JPasswordField passwordField = new JPasswordField(FIELD_COLUMNS);
    private final JButton signInButton = new JButton("Sign in");
    private final JButton createButton = new JButton("Create account");
    private final JButton offlineButton = new JButton("Continue offline");
    private final JLabel messageLabel = new JLabel(" ");

    /**
     * Creates the dialog.
     *
     * @param viewModel       the sign-in view model
     * @param controller      the sign-in controller
     * @param defaultUsername a name to fill in, e.g. from config.properties; may be blank
     */
    public SignInDialog(ViewModel<SignInState> viewModel, SignInController controller, String defaultUsername) {
        super((Frame) null, "Sign in to NorthWatch", ModalityType.APPLICATION_MODAL);
        this.viewModel = viewModel;
        this.controller = controller;
        // Closing the window is the same as "Continue offline", so the app always opens.
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                continueOffline();
            }
        });

        usernameField.setText(defaultUsername == null ? "" : defaultUsername);
        // Never let the layout shrink the boxes to nothing when a long message needs room.
        usernameField.setMinimumSize(usernameField.getPreferredSize());
        passwordField.setMinimumSize(passwordField.getPreferredSize());

        final JPanel fields = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(GAP, GAP, GAP, GAP);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.gridy = 0;
        fields.add(new JLabel("Username:"), c);
        c.gridx = 1;
        fields.add(usernameField, c);
        c.gridx = 0;
        c.gridy = 1;
        fields.add(new JLabel("Password:"), c);
        c.gridx = 1;
        fields.add(passwordField, c);

        final JLabel hint = new JLabel("<html>Sign in to keep your watchlist in the cloud, "
                + "or continue offline to keep it on this computer only.</html>");

        final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(offlineButton);
        buttons.add(createButton);
        buttons.add(signInButton);

        final JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(messageLabel, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.SOUTH);

        final JPanel content = new JPanel(new BorderLayout(GAP, GAP));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        content.add(hint, BorderLayout.NORTH);
        content.add(fields, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        setContentPane(content);

        signInButton.addActionListener(event -> signIn());
        passwordField.addActionListener(event -> signIn());
        createButton.addActionListener(event -> createAccount());
        offlineButton.addActionListener(event -> continueOffline());
        getRootPane().setDefaultButton(signInButton);

        viewModel.addPropertyChangeListener(this);
        pack();
        setSize(new Dimension(Math.max(WIDTH, getWidth()), getHeight()));
        setLocationRelativeTo(null);
    }

    /**
     * Shows the dialog and waits until someone is signed in.
     *
     * @return the signed-in username
     */
    public String showAndWait() {
        setVisible(true);
        return viewModel.getState().getSignedInUser();
    }

    private void signIn() {
        final String username = usernameField.getText();
        final String password = new String(passwordField.getPassword());
        runInBackground(() -> controller.signIn(username, password));
    }

    private void createAccount() {
        final String username = usernameField.getText();
        final String password = new String(passwordField.getPassword());
        runInBackground(() -> controller.createAccount(username, password));
    }

    private void continueOffline() {
        final String username = usernameField.getText();
        runInBackground(() -> controller.continueOffline(username));
    }

    /**
     * Runs a controller call off the Swing event thread and disables the buttons meanwhile.
     *
     * @param action the call to make
     */
    private void runInBackground(Runnable action) {
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                action.run();
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        signInButton.setEnabled(!busy);
        createButton.setEnabled(!busy);
        offlineButton.setEnabled(!busy);
        if (busy) {
            messageLabel.setText("Connecting...");
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        SwingUtilities.invokeLater(() -> {
            final SignInState state = viewModel.getState();
            if (!state.getSignedInUser().isEmpty()) {
                dispose();
                return;
            }
            messageLabel.setText(state.getError().isEmpty() ? " " : "<html>" + escape(state.getError()) + "</html>");
            growToFit();
        });
    }

    /** Makes the window taller (never narrower) when a message wraps onto more lines. */
    private void growToFit() {
        final int width = getWidth();
        pack();
        setSize(Math.max(width, getWidth()), getHeight());
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
