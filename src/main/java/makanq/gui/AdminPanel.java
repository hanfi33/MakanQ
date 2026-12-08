package makanq.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.IOException;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import makanq.exception.MakanQException;
import makanq.model.Admin;
import makanq.model.Stall;
import makanq.model.StallOwner;
import makanq.model.User;
import makanq.service.AppContext;

/**
 * Admin screen with three tabs: Stalls, Stall Owners and Campus Summary.
 */
public class AdminPanel extends RolePanel {

    private TablePanel stallTable;
    private TablePanel ownerTable;
    private final JLabel todayValue = new JLabel("-");
    private final JLabel weekValue = new JLabel("-");
    private final JLabel savedValue = new JLabel("-");
    private final BarChartPanel stallChart = new BarChartPanel();
    private final JTextArea summaryText = UiKit.textArea(true);

    public AdminPanel(AppContext app, MainFrame frame, Admin admin) {
        super(app, frame, admin);
    }

    @Override
    protected void buildTabs() {
        tabs.addTab("Stalls", tabPage(buildStallTab()));
        tabs.addTab("Stall Owners", tabPage(buildOwnerTab()));
        tabs.addTab("Campus Summary", tabPage(buildSummaryTab()));
    }

    @Override
    public void refreshAll() {
        refreshStalls();
        refreshOwners();
        refreshSummary();
    }

    // =====================================================================
    // Stalls
    // =====================================================================

    private JPanel buildStallTab() {
        stallTable = new TablePanel(new String[]{"ID", "Name", "Location", "Hours", "Owner", "Now"}, "No stalls yet");
        UiKit.columnWidths(stallTable.getTable(), 60, 230, 180, 110, 160, 90);
        UiKit.usePills(stallTable.getTable(), 5);
        JButton add = UiKit.primaryButton("Add stall");
        add.addActionListener(e -> addStall());
        JButton hours = UiKit.secondaryButton("Change hours");
        hours.addActionListener(e -> changeHours());
        JButton remove = UiKit.dangerButton("Remove stall");
        remove.addActionListener(e -> removeStall());

        JPanel page = UiKit.card(new BorderLayout(0, 10));
        page.add(UiKit.heading("Campus stalls"), BorderLayout.NORTH);
        page.add(stallTable, BorderLayout.CENTER);
        page.add(UiKit.row(add, hours, remove), BorderLayout.SOUTH);
        return page;
    }

    private void refreshStalls() {
        Stall[] stalls = app.getAdmin().listStalls();
        Object[][] rows = new Object[stalls.length][];
        for (int i = 0; i < stalls.length; i++) {
            Stall s = stalls[i];
            User owner = app.getStore().findUserById(s.getOwnerId());
            rows[i] = new Object[]{s.getId(), s.getName(), s.getLocation(), s.getHoursText(),
                owner == null ? "(no owner)" : owner.getFullName(),
                s.isOpenAt(app.getClock().now().toLocalTime()) ? "OPEN" : "CLOSED"};
        }
        stallTable.setRows(rows);
    }

    private void addStall() {
        JTextField name = new JTextField();
        JTextField loc = new JTextField();
        JTextField open = new JTextField("08:00");
        JTextField close = new JTextField("17:00");
        if (!UiKit.formDialog(this, "Add stall", new String[]{"Name", "Location", "Opens (HH:mm)", "Closes (HH:mm)"},
                new JComponent[]{name, loc, open, close})) {
            return;
        }
        try {
            Stall s = app.getAdmin().addStall(name.getText(), loc.getText(), open.getText(), close.getText());
            UiKit.showInfo(this, "Stall " + s.getId() + " added. Create its owner in the Stall Owners tab.");
            refreshAll();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    private void changeHours() {
        Object id = stallTable.selectedValue(0);
        if (id == null) {
            UiKit.showInfo(this, "Select a stall first.");
            return;
        }
        Stall s = app.getStore().findStallById((String) id);
        JTextField open = new JTextField(s.getOpenTime().toString());
        JTextField close = new JTextField(s.getCloseTime().toString());
        if (!UiKit.formDialog(this, "Hours for " + s.getName(), new String[]{"Opens (HH:mm)", "Closes (HH:mm)"},
                new JComponent[]{open, close})) {
            return;
        }
        try {
            app.getAdmin().updateStallHours(s.getId(), open.getText(), close.getText());
            refreshStalls();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    private void removeStall() {
        Object id = stallTable.selectedValue(0);
        if (id == null) {
            UiKit.showInfo(this, "Select a stall first.");
            return;
        }
        if (!UiKit.confirm(this, "Remove stall " + id + " and its menu? Past orders are kept for reports.")) {
            return;
        }
        try {
            app.getAdmin().removeStall((String) id);
            refreshAll();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    // =====================================================================
    // Stall owners
    // =====================================================================

    private JPanel buildOwnerTab() {
        ownerTable = new TablePanel(new String[]{"ID", "Username", "Full name", "Stall"}, "No stall owners yet");
        UiKit.columnWidths(ownerTable.getTable(), 60, 140, 260, 260);
        JButton add = UiKit.primaryButton("Add stall owner");
        add.addActionListener(e -> addOwner());
        JButton remove = UiKit.dangerButton("Remove owner");
        remove.addActionListener(e -> removeOwner());

        JPanel page = UiKit.card(new BorderLayout(0, 10));
        page.add(UiKit.heading("Stall owner accounts"), BorderLayout.NORTH);
        page.add(ownerTable, BorderLayout.CENTER);
        page.add(UiKit.row(add, remove), BorderLayout.SOUTH);
        return page;
    }

    private void refreshOwners() {
        StallOwner[] owners = app.getAdmin().listOwners();
        Object[][] rows = new Object[owners.length][];
        for (int i = 0; i < owners.length; i++) {
            Stall s = app.getStore().findStallById(owners[i].getStallId());
            rows[i] = new Object[]{owners[i].getId(), owners[i].getUsername(), owners[i].getFullName(),
                s == null ? "(none)" : s.getName()};
        }
        ownerTable.setRows(rows);
    }

    private void addOwner() {
        // only stalls without an owner can get a new one
        Stall[] stalls = app.getAdmin().listStalls();
        int free = 0;
        for (int i = 0; i < stalls.length; i++) {
            if (app.getStore().findOwnerOfStall(stalls[i].getId()) == null) {
                free++;
            }
        }
        if (free == 0) {
            UiKit.showInfo(this, "Every stall already has an owner. Add a new stall first.");
            return;
        }
        Stall[] freeStalls = new Stall[free];
        String[] names = new String[free];
        int k = 0;
        for (int i = 0; i < stalls.length; i++) {
            if (app.getStore().findOwnerOfStall(stalls[i].getId()) == null) {
                freeStalls[k] = stalls[i];
                names[k] = stalls[i].getId() + " - " + stalls[i].getName();
                k++;
            }
        }
        JTextField user = new JTextField();
        JPasswordField pass = new JPasswordField();
        JTextField name = new JTextField();
        JComboBox<String> stall = new JComboBox<>(names);
        if (!UiKit.formDialog(this, "Add stall owner", new String[]{"Username", "Password (6+)", "Full name", "Stall"},
                new JComponent[]{user, pass, name, stall})) {
            return;
        }
        try {
            app.getAdmin().addOwner(user.getText(), new String(pass.getPassword()), name.getText(),
                    freeStalls[stall.getSelectedIndex()].getId());
            refreshAll();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    private void removeOwner() {
        Object id = ownerTable.selectedValue(0);
        if (id == null) {
            UiKit.showInfo(this, "Select an owner first.");
            return;
        }
        if (!UiKit.confirm(this, "Remove owner account " + id + "? The stall will have no owner.")) {
            return;
        }
        try {
            app.getAdmin().removeOwner((String) id);
            refreshAll();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    // =====================================================================
    // Campus summary
    // =====================================================================

    private JPanel buildSummaryTab() {
        JPanel stats = UiKit.clear(new GridLayout(1, 3, Theme.PAD, 0));
        stats.add(UiKit.statCard("Campus sales today", todayValue));
        stats.add(UiKit.statCard("Campus sales, last 7 days", weekValue));
        stats.add(UiKit.statCard("Food saved by AI promotions (portions)", savedValue));

        JButton save = UiKit.secondaryButton("Save summary to file");
        save.addActionListener(e -> saveSummary());
        JButton refresh = UiKit.secondaryButton("Refresh");
        refresh.addActionListener(e -> refreshSummary());

        JPanel textCard = UiKit.card(new BorderLayout(0, 6));
        textCard.add(UiKit.label("Summary"), BorderLayout.NORTH);
        textCard.add(UiKit.scroll(summaryText), BorderLayout.CENTER);
        textCard.setPreferredSize(new Dimension(520, 0));

        JPanel lower = UiKit.clear(new BorderLayout(Theme.PAD, 0));
        lower.add(stallChart, BorderLayout.CENTER);
        lower.add(textCard, BorderLayout.EAST);

        JPanel top = UiKit.clear(new BorderLayout(0, Theme.PAD));
        top.add(UiKit.row(UiKit.heading("Campus summary"), save, refresh), BorderLayout.NORTH);
        top.add(stats, BorderLayout.CENTER);

        JPanel page = UiKit.clear(new BorderLayout(0, Theme.PAD));
        page.add(top, BorderLayout.NORTH);
        page.add(lower, BorderLayout.CENTER);
        return page;
    }

    private void refreshSummary() {
        LocalDate today = app.getClock().today();
        Stall[] stalls = app.getAdmin().listStalls();
        String[] labels = new String[stalls.length];
        double[] week = new double[stalls.length];
        double todayTotal = 0;
        double weekTotal = 0;
        for (int i = 0; i < stalls.length; i++) {
            labels[i] = stalls[i].getName();
            double[] series = app.getReports().dailySeries(stalls[i].getId(), today.minusDays(6), today);
            for (int d = 0; d < series.length; d++) {
                week[i] += series[d];
            }
            weekTotal += week[i];
            todayTotal += app.getReports().dailySales(stalls[i].getId(), today);
        }
        stallChart.setData("Sales per stall, last 7 days (RM)", labels, week);
        todayValue.setText(String.format("RM %.2f", todayTotal));
        weekValue.setText(String.format("RM %.2f", weekTotal));
        savedValue.setText(String.valueOf(app.getPromotions().totalPortionsSavedFromAI()));
        summaryText.setText(app.getReports().campusSummary());
        summaryText.setCaretPosition(0);
    }

    private void saveSummary() {
        try {
            String path = app.getReports().saveReport("campus_summary", app.getReports().campusSummary());
            UiKit.showInfo(this, "Summary saved to " + path);
        } catch (IOException e) {
            UiKit.showError(this, e);
        }
    }
}
