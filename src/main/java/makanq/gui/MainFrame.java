package makanq.gui;

import java.awt.CardLayout;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.UIManager;
import makanq.model.Admin;
import makanq.model.StallOwner;
import makanq.model.Student;
import makanq.model.User;
import makanq.service.AppContext;

/**
 * The single application window. A CardLayout swaps between the login
 * screen, the registration screen and the logged-in role screen.
 */
public class MainFrame extends JFrame {

    private final AppContext app;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final LoginPanel loginPanel;
    private final RegisterPanel registerPanel;
    private RolePanel current;

    public MainFrame(AppContext app) {
        super("MakanQ - Campus Food-Stall Ordering System");
        this.app = app;
        applyGlobalStyle();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setMinimumSize(new Dimension(950, 620));
        setLocationRelativeTo(null); // centre on screen

        loginPanel = new LoginPanel(app, this);
        registerPanel = new RegisterPanel(app, this);
        root.add(loginPanel, "login");
        root.add(registerPanel, "register");
        setContentPane(root);
        showLogin();
    }

    /** Fonts for standard Swing dialogs and tabs. */
    private void applyGlobalStyle() {
        UIManager.put("OptionPane.messageFont", Theme.BODY);
        UIManager.put("OptionPane.buttonFont", Theme.BODY_BOLD);
        UIManager.put("TabbedPane.font", Theme.BODY_BOLD);
        UIManager.put("ToolTip.font", Theme.SMALL);
    }

    public void showLogin() {
        loginPanel.reset();
        cards.show(root, "login");
        getRootPane().setDefaultButton(loginPanel.getLoginButton()); // Enter = login
    }

    public void showRegister() {
        registerPanel.reset();
        cards.show(root, "register");
        getRootPane().setDefaultButton(registerPanel.getRegisterButton());
    }

    /**
     * Opens the right screen for the user. The user object decides which
     * panel is created (Student, StallOwner or Admin).
     */
    public void onLogin(User user) {
        if (user instanceof Student) {
            current = new StudentPanel(app, this, (Student) user);
        } else if (user instanceof StallOwner) {
            current = new StallOwnerPanel(app, this, (StallOwner) user);
        } else if (user instanceof Admin) {
            current = new AdminPanel(app, this, (Admin) user);
        } else {
            return;
        }
        current.init();
        root.add(current, "app");
        getRootPane().setDefaultButton(null);
        cards.show(root, "app");
    }

    /** Removes the role screen and goes back to login. */
    public void logout() {
        if (current != null) {
            current.dispose();
            root.remove(current);
            current = null;
        }
        showLogin();
    }
}
