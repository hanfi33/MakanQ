package makanq.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import makanq.model.User;
import makanq.service.AppContext;

/**
 * Abstract parent of the three role screens (StudentPanel, StallOwnerPanel,
 * AdminPanel). It builds the shared header bar (app name, logged-in user,
 * logout button) and a tabbed area. Each subclass overrides buildTabs() and
 * refreshAll() - inheritance and polymorphism in the GUI layer too.
 */
public abstract class RolePanel extends JPanel {

    protected final AppContext app;
    protected final MainFrame frame;
    protected final JTabbedPane tabs = new JTabbedPane();

    protected RolePanel(AppContext app, MainFrame frame, User user) {
        this.app = app;
        this.frame = frame;
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        add(buildHeader(user), BorderLayout.NORTH);

        tabs.setFont(Theme.BODY_BOLD);
        tabs.setBackground(Theme.BACKGROUND);
        JPanel body = UiKit.clear(new BorderLayout());
        body.setBorder(BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));
        body.add(tabs, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    /**
     * Called by MainFrame right after the constructor, so subclass fields
     * already exist when buildTabs() runs.
     */
    public final void init() {
        buildTabs();
        tabs.addChangeListener(e -> refreshAll());
        refreshAll();
    }

    /** Subclasses add their tabs here. */
    protected abstract void buildTabs();

    /** Subclasses reload every table/label from the services. */
    public abstract void refreshAll();

    /** Called when the user logs out (e.g. to stop timers). */
    public void dispose() {
    }

    /** Orange header bar: app name on the left, user + logout on the right. */
    private JPanel buildHeader(User user) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.PRIMARY);
        bar.setBorder(BorderFactory.createEmptyBorder(10, Theme.PAD_LARGE, 10, Theme.PAD_LARGE));

        JLabel logo = new JLabel("MakanQ");
        logo.setFont(Theme.HEADING);
        logo.setForeground(Color.WHITE);
        JLabel tag = new JLabel("   Campus Food-Stall Ordering");
        tag.setFont(Theme.SMALL);
        tag.setForeground(new Color(0xFFE3D3));
        JPanel left = UiKit.clear(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.add(logo);
        left.add(tag);

        String clockText = app.getClock().isDemoTime() ? "Demo time " + app.getClock().now().toLocalTime() + "   " : "";
        JLabel who = new JLabel(clockText + user.getFullName() + "  ");
        who.setFont(Theme.BODY);
        who.setForeground(Color.WHITE);
        PillLabel role = new PillLabel(user.getRole());
        role.setColors(new Color(0xFFE3D3), Theme.PRIMARY_DARK);
        JButton logout = UiKit.flatButton("Logout", new Color(0xB03A0B), new Color(0x8F2F09), Color.WHITE);
        logout.addActionListener(e -> {
            if (UiKit.confirm(this, "Log out?")) {
                frame.logout();
            }
        });
        JPanel right = UiKit.clear(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.add(who);
        right.add(role);
        right.add(logout);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    /** Wraps tab content with some padding on a cream background. */
    protected JPanel tabPage(JPanel content) {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(UiKit.padding(Theme.PAD));
        page.add(content, BorderLayout.CENTER);
        return page;
    }
}
