package makanq.gui;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import makanq.exception.AuthenticationException;
import makanq.model.User;
import makanq.service.AppContext;

/**
 * Login screen: username, password, Login button (Enter also logs in) and a
 * link to the student registration screen.
 */
public class LoginPanel extends JPanel {

    private final AppContext app;
    private final MainFrame frame;
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JButton loginButton = UiKit.primaryButton("Login");
    private final JLabel aiStatus = UiKit.muted("");

    public LoginPanel(AppContext app, MainFrame frame) {
        this.app = app;
        this.frame = frame;
        setLayout(new GridBagLayout()); // centres the card
        setBackground(Theme.BACKGROUND);

        JPanel card = UiKit.card(new BorderLayout());
        card.setBorder(UiKit.padding(32));
        JPanel form = UiKit.clear(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("MakanQ");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.PRIMARY);
        JLabel subtitle = UiKit.muted("Pre-order campus food. Skip the queue. Waste less.");

        styleField(username);
        styleField(password);

        loginButton.setAlignmentX(LEFT_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginButton.addActionListener(e -> doLogin());

        JLabel register = new JLabel("<html>New student? <u>Create an account</u></html>");
        register.setFont(Theme.BODY);
        register.setForeground(Theme.PRIMARY_DARK);
        register.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        register.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                frame.showRegister();
            }
        });

        JLabel demo = UiKit.muted("<html>Demo: admin/admin123 · kakros/owner123 · aiman/pass123</html>");

        add(form, title);
        add(form, subtitle);
        form.add(Box.createVerticalStrut(24));
        add(form, UiKit.label("Username"));
        add(form, username);
        form.add(Box.createVerticalStrut(12));
        add(form, UiKit.label("Password"));
        add(form, password);
        form.add(Box.createVerticalStrut(20));
        form.add(loginButton);
        form.add(Box.createVerticalStrut(14));
        add(form, register);
        form.add(Box.createVerticalStrut(18));
        add(form, demo);
        add(form, aiStatus);

        card.add(form);
        card.setPreferredSize(new Dimension(400, 470));
        add(card);
    }

    private void add(JPanel form, JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        form.add(c);
    }

    private void styleField(JTextField f) {
        f.setFont(Theme.BODY);
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        f.setPreferredSize(new Dimension(300, 36));
    }

    /** Calls AuthService; shows the error message if login fails. */
    private void doLogin() {
        try {
            User user = app.getAuth().login(username.getText(), new String(password.getPassword()));
            frame.onLogin(user);
        } catch (AuthenticationException e) {
            UiKit.showError(this, e);
            password.setText("");
            password.requestFocusInWindow();
        }
    }

    /** Clears the fields and updates the AI status line. */
    public void reset() {
        username.setText("");
        password.setText("");
        aiStatus.setText(app.getAi().isConfigured()
                ? "AI: ILMU key found (model " + app.getAi().getModel() + ")"
                : "AI: no key in config.txt - smart-rule fallback mode");
        username.requestFocusInWindow();
    }

    public JButton getLoginButton() {
        return loginButton;
    }
}
