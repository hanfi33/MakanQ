package makanq.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import makanq.exception.AuthenticationException;
import makanq.model.Student;
import makanq.service.AppContext;

/**
 * Student registration screen. Validation (unique username, 6+ character
 * password, matric format) happens in AuthService, not here.
 */
public class RegisterPanel extends JPanel {

    private final AppContext app;
    private final MainFrame frame;
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JTextField fullName = new JTextField();
    private final JTextField matric = new JTextField();
    private final JButton registerButton = UiKit.primaryButton("Create account");

    public RegisterPanel(AppContext app, MainFrame frame) {
        this.app = app;
        this.frame = frame;
        setLayout(new GridBagLayout());
        setBackground(Theme.BACKGROUND);

        JPanel card = UiKit.card(new BorderLayout());
        card.setBorder(UiKit.padding(32));
        JPanel form = UiKit.clear(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        add(form, UiKit.heading("Student registration"));
        add(form, UiKit.muted("Stall owners are added by the admin."));
        form.add(Box.createVerticalStrut(16));
        field(form, "Username (3-20 letters, digits or _)", username);
        field(form, "Password (at least 6 characters)", password);
        field(form, "Full name", fullName);
        field(form, "Matric number", matric);
        form.add(Box.createVerticalStrut(10));

        JButton back = UiKit.secondaryButton("Back to login");
        back.addActionListener(e -> frame.showLogin());
        registerButton.addActionListener(e -> doRegister());
        JPanel buttons = UiKit.row(registerButton, back);
        add(form, buttons);

        card.add(form);
        card.setPreferredSize(new Dimension(420, 500));
        add(card);
    }

    private void field(JPanel form, String label, JTextField f) {
        add(form, UiKit.label(label));
        f.setFont(Theme.BODY);
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        add(form, f);
        form.add(Box.createVerticalStrut(10));
    }

    private void add(JPanel form, JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        form.add(c);
    }

    private void doRegister() {
        try {
            Student s = app.getAuth().registerStudent(username.getText(), new String(password.getPassword()),
                    fullName.getText(), matric.getText());
            UiKit.showInfo(this, "Welcome, " + s.getFullName() + "! You can now log in as '" + s.getUsername() + "'.");
            frame.showLogin();
        } catch (AuthenticationException e) {
            UiKit.showError(this, e);
        }
    }

    public void reset() {
        username.setText("");
        password.setText("");
        fullName.setText("");
        matric.setText("");
    }

    public JButton getRegisterButton() {
        return registerButton;
    }
}
