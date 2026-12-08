package makanq.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import makanq.ai.AdviceResult;
import makanq.ai.Suggestion;
import makanq.exception.InvalidInputException;
import makanq.exception.MakanQException;
import makanq.model.MenuItem;
import makanq.model.Order;
import makanq.model.OrderStatus;
import makanq.model.Promotion;
import makanq.model.Stall;
import makanq.model.StallOwner;
import makanq.model.User;
import makanq.service.AdminService;
import makanq.service.AppContext;
import makanq.service.ItemSales;

/**
 * Stall owner screen with five tabs: Orders, Menu, Sales, AI Suggestions
 * and Promotions. Every action calls a service and shows custom exceptions
 * in a dialog; no business rules live here.
 */
public class StallOwnerPanel extends RolePanel {

    private final StallOwner owner;

    // orders
    private final JComboBox<String> orderFilter = new JComboBox<>(new String[]{
        "Active (pending / preparing / ready)", "All", "PENDING", "PREPARING", "READY", "COLLECTED", "CANCELLED"});
    private TablePanel ordersTable;
    private JButton advanceButton;
    private Timer refreshTimer;

    // menu
    private TablePanel menuTable;

    // sales
    private final JComboBox<String> periodBox = new JComboBox<>(new String[]{"Last 7 days", "Last 14 days", "Today"});
    private final JLabel netSalesValue = new JLabel("-");
    private final JLabel orderCountValue = new JLabel("-");
    private final JLabel bestSellerValue = new JLabel("-");
    private final BarChartPanel dailyChart = new BarChartPanel();
    private TablePanel itemSalesTable;

    // AI
    private final PillLabel aiSource = new PillLabel("");
    private final JLabel aiStatus = UiKit.muted("Press the button to analyse your last 14 days of sales.");
    private final JTextArea aiText = UiKit.textArea(false);
    private final JLabel aiTextTitle = UiKit.label("MakanQ AI says:");
    private final JPanel suggestionList = UiKit.clear(null);

    // promotions
    private TablePanel promoTable;

    public StallOwnerPanel(AppContext app, MainFrame frame, StallOwner owner) {
        super(app, frame, owner);
        this.owner = owner;
    }

    @Override
    protected void buildTabs() {
        tabs.addTab("Orders", tabPage(buildOrdersTab()));
        tabs.addTab("Menu", tabPage(buildMenuTab()));
        tabs.addTab("Sales", tabPage(buildSalesTab()));
        tabs.addTab("AI Suggestions", tabPage(buildAiTab()));
        tabs.addTab("Promotions", tabPage(buildPromoTab()));
        refreshTimer = new Timer(10000, e -> refreshOrders()); // new orders appear automatically
        refreshTimer.start();
    }

    @Override
    public void dispose() {
        if (refreshTimer != null) {
            refreshTimer.stop();
        }
    }

    @Override
    public void refreshAll() {
        refreshOrders();
        refreshMenu();
        refreshSales();
        refreshPromotions();
    }

    private String stallId() {
        return owner.getStallId();
    }

    private boolean hasStall() {
        if (app.getStore().findStallById(stallId()) == null) {
            UiKit.showInfo(this, "Your account is not linked to a stall yet. Please contact the admin.");
            return false;
        }
        return true;
    }

    // =====================================================================
    // Orders
    // =====================================================================

    private JPanel buildOrdersTab() {
        ordersTable = new TablePanel(new String[]{"ID", "Time", "Queue", "Student", "Items", "Total (RM)", "Status"},
                "No orders here right now");
        UiKit.columnWidths(ordersTable.getTable(), 60, 130, 55, 150, 330, 80, 100);
        UiKit.usePills(ordersTable.getTable(), 6);
        ordersTable.getTable().getSelectionModel().addListSelectionListener(e -> updateAdvanceText());
        orderFilter.setFont(Theme.BODY);
        orderFilter.addActionListener(e -> refreshOrders());

        advanceButton = UiKit.primaryButton("Move to next status");
        advanceButton.addActionListener(e -> advanceSelected());
        JButton reject = UiKit.dangerButton("Reject (PENDING only)");
        reject.addActionListener(e -> rejectSelected());
        JButton refresh = UiKit.secondaryButton("Refresh");
        refresh.addActionListener(e -> refreshOrders());

        JPanel page = UiKit.card(new BorderLayout(0, 10));
        page.add(UiKit.row(UiKit.heading("Incoming orders"), UiKit.label("   Show:"), orderFilter), BorderLayout.NORTH);
        page.add(ordersTable, BorderLayout.CENTER);
        page.add(UiKit.row(advanceButton, reject, refresh,
                UiKit.muted("   Flow: PENDING > PREPARING > READY > COLLECTED")), BorderLayout.SOUTH);
        return page;
    }

    private void refreshOrders() {
        Object keep = ordersTable.selectedValue(0);
        int f = orderFilter.getSelectedIndex();
        Order[] list;
        if (f == 0) {
            list = app.getOrders().getActiveOrdersForStall(stallId());
        } else if (f == 1) {
            list = app.getOrders().getOrdersForStall(stallId(), null);
        } else {
            list = app.getOrders().getOrdersForStall(stallId(), OrderStatus.values()[f - 2]);
        }
        Object[][] rows = new Object[list.length][];
        for (int i = 0; i < list.length; i++) {
            Order o = list[i];
            User u = app.getStore().findUserById(o.getStudentId());
            rows[i] = new Object[]{o.getId(), o.getCreatedAt().toString().replace('T', ' '), o.getQueueNo(),
                u == null ? o.getStudentId() : u.getFullName(), o.getItemsSummary(),
                String.format("%.2f", o.getTotal()), o.getStatus().toString()};
        }
        ordersTable.setRows(rows);
        ordersTable.reselect(0, keep);
        int pending = app.getOrders().getOrdersForStall(stallId(), OrderStatus.PENDING).length;
        if (tabs.getTabCount() > 0) {
            tabs.setTitleAt(0, pending > 0 ? "Orders (" + pending + " new)" : "Orders");
        }
        updateAdvanceText();
    }

    /** Button text shows the next status, e.g. "Mark as READY". */
    private void updateAdvanceText() {
        Object status = ordersTable.selectedValue(6);
        if (status == null) {
            advanceButton.setText("Move to next status");
            return;
        }
        OrderStatus next = OrderStatus.valueOf((String) status).nextInFlow();
        advanceButton.setText(next == null ? "No next status" : "Mark as " + next);
    }

    private void advanceSelected() {
        Object id = ordersTable.selectedValue(0);
        if (id == null) {
            UiKit.showInfo(this, "Select an order first.");
            return;
        }
        try {
            app.getOrders().advanceStatus(owner, (String) id);
            refreshOrders();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    private void rejectSelected() {
        Object id = ordersTable.selectedValue(0);
        if (id == null || !UiKit.confirm(this, "Reject order " + id + "? Stock will be returned.")) {
            return;
        }
        try {
            app.getOrders().updateStatus(owner, (String) id, OrderStatus.CANCELLED);
            refreshAll();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    // =====================================================================
    // Menu
    // =====================================================================

    private JPanel buildMenuTab() {
        menuTable = new TablePanel(new String[]{"ID", "Item", "Category", "Price (RM)", "Stock today", "Daily quota", "Available"},
                "No menu items yet - add your first dish!");
        UiKit.columnWidths(menuTable.getTable(), 60, 230, 100, 90, 90, 90, 80);
        JButton add = UiKit.primaryButton("Add item");
        add.addActionListener(e -> addItem());
        JButton edit = UiKit.secondaryButton("Edit");
        edit.addActionListener(e -> editItem());
        JButton stock = UiKit.secondaryButton("Set stock");
        stock.addActionListener(e -> setStock());
        JButton restock = UiKit.secondaryButton("Restock all (new day)");
        restock.addActionListener(e -> restockAll());
        JButton remove = UiKit.dangerButton("Remove");
        remove.addActionListener(e -> removeItem());

        JPanel page = UiKit.card(new BorderLayout(0, 10));
        page.add(UiKit.row(UiKit.heading("My menu"),
                UiKit.muted("   Daily quota = portions you prepare each day (used by the AI to spot leftovers).")),
                BorderLayout.NORTH);
        page.add(menuTable, BorderLayout.CENTER);
        page.add(UiKit.row(add, edit, stock, restock, remove), BorderLayout.SOUTH);
        return page;
    }

    private void refreshMenu() {
        Object keep = menuTable.selectedValue(0);
        MenuItem[] menu = app.getMenu().listMenu(stallId());
        Object[][] rows = new Object[menu.length][];
        for (int i = 0; i < menu.length; i++) {
            MenuItem m = menu[i];
            rows[i] = new Object[]{m.getId(), m.getName(), m.getCategory(), String.format("%.2f", m.getPrice()),
                m.getStock(), m.getDailyQuota(), m.isAvailable() ? "Yes" : "No"};
        }
        menuTable.setRows(rows);
        menuTable.reselect(0, keep);
    }

    private void addItem() {
        if (!hasStall()) {
            return;
        }
        JTextField name = new JTextField();
        JTextField cat = new JTextField();
        JTextField price = new JTextField();
        JTextField quota = new JTextField("10");
        if (!UiKit.formDialog(this, "Add menu item", new String[]{"Name", "Category", "Price (RM)", "Portions per day"},
                new JComponent[]{name, cat, price, quota})) {
            return;
        }
        try {
            app.getMenu().addItem(owner, name.getText(), cat.getText(), parseDouble(price.getText(), "Price"),
                    parseInt(quota.getText(), "Portions per day"));
            refreshMenu();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    private void editItem() {
        MenuItem m = selectedMenuItem();
        if (m == null) {
            return;
        }
        JTextField name = new JTextField(m.getName());
        JTextField cat = new JTextField(m.getCategory());
        JTextField price = new JTextField(String.format("%.2f", m.getPrice()));
        JTextField quota = new JTextField(String.valueOf(m.getDailyQuota()));
        JCheckBox avail = new JCheckBox("Available to order", m.isAvailable());
        avail.setOpaque(false);
        if (!UiKit.formDialog(this, "Edit " + m.getId(), new String[]{"Name", "Category", "Price (RM)", "Portions per day", ""},
                new JComponent[]{name, cat, price, quota, avail})) {
            return;
        }
        try {
            app.getMenu().updateItem(owner, m.getId(), name.getText(), cat.getText(),
                    parseDouble(price.getText(), "Price"), parseInt(quota.getText(), "Portions per day"), avail.isSelected());
            refreshMenu();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    private void setStock() {
        MenuItem m = selectedMenuItem();
        if (m == null) {
            return;
        }
        JTextField stock = new JTextField(String.valueOf(m.getStock()));
        if (!UiKit.formDialog(this, "Stock for " + m.getName(), new String[]{"Portions left today"},
                new JComponent[]{stock})) {
            return;
        }
        try {
            app.getMenu().setStock(owner, m.getId(), parseInt(stock.getText(), "Stock"));
            refreshMenu();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    private void restockAll() {
        if (!UiKit.confirm(this, "Start a new day? Every item's stock goes back to its daily quota.")) {
            return;
        }
        try {
            int n = app.getMenu().restockAll(owner);
            UiKit.showInfo(this, n + " item(s) restocked.");
            refreshMenu();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    private void removeItem() {
        MenuItem m = selectedMenuItem();
        if (m == null || !UiKit.confirm(this, "Remove " + m.getName() + " from the menu?")) {
            return;
        }
        try {
            app.getMenu().removeItem(owner, m.getId());
            refreshMenu();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    private MenuItem selectedMenuItem() {
        Object id = menuTable.selectedValue(0);
        if (id == null) {
            UiKit.showInfo(this, "Select a menu item first.");
            return null;
        }
        return app.getStore().findMenuItemById((String) id);
    }

    /** Turns typed text into a number, or throws our custom exception. */
    private double parseDouble(String text, String field) throws InvalidInputException {
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(field + " must be a number, e.g. 4.50.");
        }
    }

    private int parseInt(String text, String field) throws InvalidInputException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(field + " must be a whole number.");
        }
    }

    // =====================================================================
    // Sales
    // =====================================================================

    private JPanel buildSalesTab() {
        periodBox.setFont(Theme.BODY);
        periodBox.addActionListener(e -> refreshSales());
        JButton save = UiKit.secondaryButton("Save report to file");
        save.addActionListener(e -> saveSalesReport());

        JPanel stats = UiKit.clear(new GridLayout(1, 3, Theme.PAD, 0));
        stats.add(UiKit.statCard("Net sales (after discounts)", netSalesValue));
        stats.add(UiKit.statCard("Orders", orderCountValue));
        stats.add(UiKit.statCard("Best seller", bestSellerValue));

        itemSalesTable = new TablePanel(new String[]{"Item", "Qty", "Revenue (RM)"}, "No sales in this period");
        UiKit.columnWidths(itemSalesTable.getTable(), 180, 50, 90);
        JPanel itemsCard = UiKit.card(new BorderLayout(0, 8));
        itemsCard.add(UiKit.label("Sales by item"), BorderLayout.NORTH);
        itemsCard.add(itemSalesTable, BorderLayout.CENTER);
        itemsCard.setPreferredSize(new Dimension(360, 0));

        JPanel charts = UiKit.clear(new BorderLayout(Theme.PAD, 0));
        charts.add(dailyChart, BorderLayout.CENTER);
        charts.add(itemsCard, BorderLayout.EAST);

        JPanel top = UiKit.clear(new BorderLayout(0, Theme.PAD));
        top.add(UiKit.row(UiKit.heading("Sales report"), UiKit.label("   Period:"), periodBox, save), BorderLayout.NORTH);
        top.add(stats, BorderLayout.CENTER);

        JPanel page = UiKit.clear(new BorderLayout(0, Theme.PAD));
        page.add(top, BorderLayout.NORTH);
        page.add(charts, BorderLayout.CENTER);
        return page;
    }

    private LocalDate periodStart() {
        LocalDate today = app.getClock().today();
        int p = periodBox.getSelectedIndex();
        return p == 2 ? today : today.minusDays(p == 0 ? 6 : 13);
    }

    private void refreshSales() {
        LocalDate today = app.getClock().today();
        LocalDate from = periodStart();
        double[] series = app.getReports().dailySeries(stallId(), from, today);
        String[] labels = new String[series.length];
        double total = 0;
        for (int i = 0; i < series.length; i++) {
            LocalDate d = from.plusDays(i);
            labels[i] = d.getDayOfMonth() + "/" + d.getMonthValue();
            total += series[i];
        }
        dailyChart.setData("Daily sales (RM)", labels, series);
        netSalesValue.setText(String.format("RM %.2f", total));
        orderCountValue.setText(String.valueOf(app.getReports().orderCount(stallId(), from, today)));
        ItemSales[] items = app.getReports().salesByItem(stallId(), from, today);
        Object[][] rows = new Object[items.length][];
        int bestQty = -1;
        String best = "-";
        for (int i = 0; i < items.length; i++) {
            rows[i] = new Object[]{items[i].getItemName(), items[i].getQuantity(),
                String.format("%.2f", items[i].getRevenue())};
            if (items[i].getQuantity() > bestQty) {
                bestQty = items[i].getQuantity();
                best = items[i].getItemName();
            }
        }
        bestSellerValue.setText(best);
        itemSalesTable.setRows(rows);
    }

    private void saveSalesReport() {
        String report = app.getReports().buildStallReport(stallId(), periodStart(), app.getClock().today());
        try {
            String path = app.getReports().saveReport("sales_" + stallId(), report);
            UiKit.showInfo(this, "Report saved to " + path);
        } catch (IOException e) {
            UiKit.showError(this, e);
        }
    }

    // =====================================================================
    // AI Suggestions
    // =====================================================================

    private JPanel buildAiTab() {
        JButton ask = UiKit.primaryButton("Get AI promotion suggestions");
        ask.addActionListener(e -> askAi(ask));

        JPanel top = UiKit.card(new BorderLayout(0, 6));
        top.add(UiKit.row(UiKit.heading("AI promotion advisor"), ask), BorderLayout.NORTH);
        top.add(UiKit.row(aiSource, aiStatus), BorderLayout.SOUTH);

        aiText.setRows(7);
        JPanel aiCard = UiKit.card(new BorderLayout(0, 6));
        aiCard.add(aiTextTitle, BorderLayout.NORTH);
        aiCard.add(UiKit.scroll(aiText), BorderLayout.CENTER);
        aiCard.setPreferredSize(new Dimension(0, 200));

        suggestionList.setLayout(new BoxLayout(suggestionList, BoxLayout.Y_AXIS));
        JPanel listCard = UiKit.card(new BorderLayout(0, 6));
        listCard.add(UiKit.label("Smart-rule suggestions (one click turns them into a promotion)"), BorderLayout.NORTH);
        listCard.add(UiKit.scroll(suggestionList), BorderLayout.CENTER);

        JPanel centre = UiKit.clear(new BorderLayout(0, Theme.PAD));
        centre.add(aiCard, BorderLayout.NORTH);
        centre.add(listCard, BorderLayout.CENTER);

        JPanel page = UiKit.clear(new BorderLayout(0, Theme.PAD));
        page.add(top, BorderLayout.NORTH);
        page.add(centre, BorderLayout.CENTER);
        return page;
    }

    /** Runs the analysis + AI call in a SwingWorker with a "Thinking..." label. */
    private void askAi(JButton button) {
        if (!hasStall()) {
            return;
        }
        button.setEnabled(false);
        aiSource.setStyleFor("");
        aiStatus.setText("Thinking... analysing 14 days of sales");
        aiText.setText("");
        new SwingWorker<AdviceResult, Void>() {
            @Override
            protected AdviceResult doInBackground() {
                return app.getPromotionAdvisor().getAdvice(owner);
            }

            @Override
            protected void done() {
                button.setEnabled(true);
                try {
                    AdviceResult r = get();
                    aiSource.setStyleFor(r.getSourceLabel());
                    aiStatus.setText(r.getNotice().isEmpty() ? "Done."
                            : "<html><font color='#B35C00'>" + r.getNotice() + "</font></html>");
                    aiTextTitle.setText(r.isAiGenerated() ? "MakanQ AI (ILMU) says:" : "Smart-rule summary (offline fallback):");
                    aiText.setText(r.getText());
                    aiText.setCaretPosition(0);
                    showSuggestions(r.getSuggestions());
                } catch (Exception e) {
                    aiStatus.setText("Something went wrong: " + e.getMessage());
                }
            }
        }.execute();
    }

    /** One rounded card per suggestion with a "Create promotion" button. */
    private void showSuggestions(Suggestion[] list) {
        suggestionList.removeAll();
        if (list.length == 0) {
            suggestionList.add(UiKit.muted("No suggestions - sales look balanced."));
        }
        for (int i = 0; i < list.length; i++) {
            final Suggestion s = list[i];
            JPanel card = UiKit.card(new BorderLayout(10, 4));
            card.setBackground(Theme.ROW_ALT);
            JLabel title = UiKit.label(s.getActionText());
            title.setFont(Theme.BODY_BOLD);
            JLabel reason = UiKit.muted("<html><body style='width:560px'>" + s.getReason()
                    + " &nbsp;<b>Est. food saved: " + s.getPortionsSaved() + " portion(s)/day</b></body></html>");
            JPanel text = UiKit.clear(new BorderLayout(0, 4));
            text.add(UiKit.row(new PillLabel(s.getType()), title), BorderLayout.NORTH);
            text.add(reason, BorderLayout.CENTER);
            JButton create = UiKit.primaryButton("Create promotion");
            create.addActionListener(e -> createFromSuggestion(s));
            card.add(text, BorderLayout.CENTER);
            JPanel buttonBox = UiKit.clear(new GridBagLayout()); // keeps the button its normal height
            buttonBox.add(create);
            card.add(buttonBox, BorderLayout.EAST);
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height + 10));
            suggestionList.add(card);
            suggestionList.add(Box.createVerticalStrut(8));
        }
        suggestionList.revalidate();
        suggestionList.repaint();
    }

    private void createFromSuggestion(Suggestion s) {
        if (!UiKit.confirm(this, "Create promotion: " + s.getActionText() + "?")) {
            return;
        }
        try {
            Promotion p = app.getPromotionAdvisor().createFromSuggestion(owner, s);
            UiKit.showInfo(this, "Promotion " + p.getId() + " created (" + p.getPercentOff() + "% off, "
                    + p.getStart().toString().replace('T', ' ') + " to " + p.getEnd().toLocalTime() + ").");
            refreshPromotions();
            refreshMenu();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    // =====================================================================
    // Promotions
    // =====================================================================

    private JPanel buildPromoTab() {
        promoTable = new TablePanel(new String[]{"ID", "Item", "Discount", "Start", "End", "Status", "Source"},
                "No promotions yet");
        UiKit.columnWidths(promoTable.getTable(), 60, 220, 80, 140, 140, 100, 90);
        UiKit.usePills(promoTable.getTable(), 5);
        JButton create = UiKit.primaryButton("Create promotion");
        create.addActionListener(e -> createPromotion());
        JButton remove = UiKit.dangerButton("Remove");
        remove.addActionListener(e -> removePromotion());

        JPanel page = UiKit.card(new BorderLayout(0, 10));
        page.add(UiKit.row(UiKit.heading("Promotions"), UiKit.muted("   1-50% off, one active promotion per item.")),
                BorderLayout.NORTH);
        page.add(promoTable, BorderLayout.CENTER);
        page.add(UiKit.row(create, remove), BorderLayout.SOUTH);
        return page;
    }

    private void refreshPromotions() {
        Promotion[] list = app.getPromotions().listForStall(stallId());
        Object[][] rows = new Object[list.length][];
        for (int i = 0; i < list.length; i++) {
            Promotion p = list[i];
            MenuItem m = app.getStore().findMenuItemById(p.getMenuItemId());
            rows[i] = new Object[]{p.getId(), m == null ? p.getMenuItemId() : m.getName(), p.getPercentOff() + "%",
                p.getStart().toString().replace('T', ' '), p.getEnd().toString().replace('T', ' '),
                app.getPromotions().statusOf(p), p.isFromAI() ? "AI suggestion" : "Manual"};
        }
        promoTable.setRows(rows);
    }

    private void createPromotion() {
        if (!hasStall()) {
            return;
        }
        MenuItem[] menu = app.getMenu().listMenu(stallId());
        if (menu.length == 0) {
            UiKit.showInfo(this, "Add menu items first.");
            return;
        }
        String[] names = new String[menu.length];
        for (int i = 0; i < menu.length; i++) {
            names[i] = menu[i].getId() + " - " + menu[i].getName();
        }
        Stall stall = app.getStore().findStallById(stallId());
        JComboBox<String> item = new JComboBox<>(names);
        JSpinner pct = new JSpinner(new SpinnerNumberModel(10, 1, 50, 1));
        JComboBox<String> day = new JComboBox<>(new String[]{"Today", "Tomorrow"});
        // default: the last 2 hours before closing (a typical leftover-clearing deal)
        JTextField start = new JTextField(stall.getCloseTime().minusHours(2).toString());
        JTextField end = new JTextField(stall.getCloseTime().toString());
        if (!UiKit.formDialog(this, "Create promotion", new String[]{"Item", "Discount %", "Day", "Start (HH:mm)", "End (HH:mm)"},
                new JComponent[]{item, pct, day, start, end})) {
            return;
        }
        try {
            LocalDate d = app.getClock().today().plusDays(day.getSelectedIndex());
            LocalDateTime s = d.atTime(AdminService.parseTime(start.getText(), "Start time"));
            LocalDateTime e = d.atTime(AdminService.parseTime(end.getText(), "End time"));
            app.getPromotions().createPromotion(owner, menu[item.getSelectedIndex()].getId(), (Integer) pct.getValue(),
                    s, e, false, 0);
            refreshPromotions();
            refreshMenu();
        } catch (MakanQException ex) {
            UiKit.showError(this, ex);
        }
    }

    private void removePromotion() {
        Object id = promoTable.selectedValue(0);
        if (id == null) {
            UiKit.showInfo(this, "Select a promotion first.");
            return;
        }
        if (!UiKit.confirm(this, "Remove promotion " + id + "?")) {
            return;
        }
        try {
            app.getPromotions().removePromotion(owner, (String) id);
            refreshPromotions();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }
}
