package makanq.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import makanq.ai.AdviceResult;
import makanq.exception.MakanQException;
import makanq.model.MenuItem;
import makanq.model.Order;
import makanq.model.OrderStatus;
import makanq.model.Promotion;
import makanq.model.Stall;
import makanq.model.Student;
import makanq.service.AppContext;

/**
 * Student screen with three tabs:
 *  - Order Food: stall list, menu table, quantity + Add to cart, cart and Place order
 *  - My Orders : order history with a Cancel button for PENDING orders
 *  - Ask AI    : meal recommendation within a budget (AI or fallback)
 * All rules are checked by the services; this class only shows results.
 */
public class StudentPanel extends RolePanel {

    private final Student student;

    // order tab
    private JList<Stall> stallList;
    private TablePanel menuTable;
    private final JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
    private TablePanel cartTable;
    private final JLabel subtotalLabel = UiKit.label("Subtotal: RM 0.00");
    private final JLabel discountLabel = UiKit.muted(" ");
    private final JLabel totalLabel = UiKit.heading("Total: RM 0.00");
    private final JLabel stallTitle = UiKit.heading("Choose a stall");

    // the cart: parallel arrays + counter (no ArrayList)
    private final String[] cartIds = new String[10];
    private final int[] cartQtys = new int[10];
    private int cartCount = 0;
    private String cartStallId = null;

    // my orders tab
    private TablePanel ordersTable;
    private JButton cancelButton;
    private Timer refreshTimer;

    // AI tab
    private final JSpinner budgetSpinner = new JSpinner(new SpinnerNumberModel(10.0, 1.0, 100.0, 0.5));
    private final JTextField cravingField = new JTextField(22);
    private final PillLabel aiSource = new PillLabel("");
    private final JLabel aiNotice = UiKit.muted(" ");
    private final JTextArea aiText = UiKit.textArea(false);

    public StudentPanel(AppContext app, MainFrame frame, Student student) {
        super(app, frame, student);
        this.student = student;
    }

    @Override
    protected void buildTabs() {
        tabs.addTab("Order Food", tabPage(buildOrderTab()));
        tabs.addTab("My Orders", tabPage(buildOrdersTab()));
        tabs.addTab("Ask MakanQ AI", tabPage(buildAiTab()));
        // refresh order statuses every 10 seconds so students see READY
        refreshTimer = new Timer(10000, e -> refreshOrders());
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
        refreshStalls();
        refreshMenu();
        refreshCart();
        refreshOrders();
    }

    // =====================================================================
    // Order Food tab
    // =====================================================================

    private JPanel buildOrderTab() {
        JPanel page = UiKit.clear(new BorderLayout(Theme.PAD, 0));

        // left: stall list with OPEN/CLOSED badge
        stallList = new JList<>(new Stall[0]);
        stallList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        stallList.setCellRenderer(new StallRenderer());
        stallList.setFixedCellWidth(230);
        stallList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                refreshMenu();
            }
        });
        JPanel left = UiKit.card(new BorderLayout(0, 8));
        left.add(UiKit.heading("Stalls"), BorderLayout.NORTH);
        JScrollPane stallScroll = UiKit.scroll(stallList);
        stallScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        left.add(stallScroll, BorderLayout.CENTER);
        left.setPreferredSize(new Dimension(275, 0));

        // centre: menu table + add to cart
        menuTable = new TablePanel(new String[]{"ID", "Item", "Type", "Price (RM)", "Left", "Promo"},
                "Select a stall to see its menu");
        UiKit.columnWidths(menuTable.getTable(), 58, 160, 60, 75, 40, 95);
        UiKit.usePills(menuTable.getTable(), 5);
        JButton addButton = UiKit.primaryButton("Add to cart");
        addButton.addActionListener(e -> addToCart());
        qtySpinner.setFont(Theme.BODY);
        JPanel centre = UiKit.card(new BorderLayout(0, 8));
        centre.add(stallTitle, BorderLayout.NORTH);
        centre.add(menuTable, BorderLayout.CENTER);
        centre.add(UiKit.row(UiKit.label("Quantity"), qtySpinner, addButton), BorderLayout.SOUTH);

        // right: cart
        cartTable = new TablePanel(new String[]{"Item", "Qty", "RM"}, "Your cart is empty");
        UiKit.columnWidths(cartTable.getTable(), 150, 40, 60);
        JButton removeLine = UiKit.secondaryButton("Remove");
        removeLine.addActionListener(e -> removeCartLine());
        JButton clear = UiKit.secondaryButton("Clear");
        clear.addActionListener(e -> clearCart());
        JButton place = UiKit.primaryButton("Place order");
        place.addActionListener(e -> placeOrder());

        JPanel totals = UiKit.clear(new GridLayout(0, 1, 0, 2));
        totals.add(subtotalLabel);
        totals.add(discountLabel);
        totals.add(totalLabel);
        JPanel bottom = UiKit.clear(new BorderLayout(0, 8));
        bottom.add(UiKit.row(removeLine, clear), BorderLayout.NORTH);
        bottom.add(totals, BorderLayout.CENTER);
        bottom.add(place, BorderLayout.SOUTH);

        JPanel right = UiKit.card(new BorderLayout(0, 8));
        right.add(UiKit.heading("Cart"), BorderLayout.NORTH);
        right.add(cartTable, BorderLayout.CENTER);
        right.add(bottom, BorderLayout.SOUTH);
        right.setPreferredSize(new Dimension(290, 0));

        page.add(left, BorderLayout.WEST);
        page.add(centre, BorderLayout.CENTER);
        page.add(right, BorderLayout.EAST);
        return page;
    }

    /** Reloads the stall list, keeping the current selection. */
    private void refreshStalls() {
        Stall selected = stallList.getSelectedValue();
        stallList.setListData(app.getAdmin().listStalls());
        if (selected != null) {
            stallList.setSelectedValue(selected, false);
        }
    }

    /** Shows the selected stall's menu with promotion tags. */
    private void refreshMenu() {
        Stall stall = stallList.getSelectedValue();
        if (stall == null) {
            stallTitle.setText("Choose a stall");
            menuTable.setRows(new Object[0][]);
            return;
        }
        boolean open = stall.isOpenAt(app.getClock().now().toLocalTime());
        stallTitle.setText(stall.getName() + (open ? "" : "  (closed - opens " + stall.getOpenTime() + ")"));
        MenuItem[] menu = app.getMenu().listMenu(stall.getId());
        Object[][] rows = new Object[menu.length][];
        for (int i = 0; i < menu.length; i++) {
            MenuItem m = menu[i];
            Promotion p = app.getPromotions().getActivePromotionFor(m.getId());
            String promo = p == null ? "" : p.getPercentOff() + "% OFF";
            if (!m.isAvailable()) {
                promo = "UNAVAILABLE";
            }
            rows[i] = new Object[]{m.getId(), m.getName(), m.getCategory(), String.format("%.2f", m.getPrice()),
                m.getStock(), promo};
        }
        menuTable.setRows(rows);
    }

    /** Adds the selected menu item to the cart (one stall per cart). */
    private void addToCart() {
        Stall stall = stallList.getSelectedValue();
        Object id = menuTable.selectedValue(0);
        if (stall == null || id == null) {
            UiKit.showInfo(this, "Select a stall and a menu item first.");
            return;
        }
        if (cartStallId != null && !cartStallId.equals(stall.getId())) {
            if (!UiKit.confirm(this, "Your cart has items from another stall. Clear it and start a new cart?")) {
                return;
            }
            clearCart();
        }
        int qty = (Integer) qtySpinner.getValue();
        // same item again -> increase its quantity
        for (int i = 0; i < cartCount; i++) {
            if (cartIds[i].equals(id)) {
                cartQtys[i] += qty;
                refreshCart();
                return;
            }
        }
        if (cartCount == cartIds.length) {
            UiKit.showInfo(this, "Your cart is full (max 10 different items).");
            return;
        }
        cartIds[cartCount] = (String) id;
        cartQtys[cartCount] = qty;
        cartCount++;
        cartStallId = stall.getId();
        refreshCart();
    }

    private void removeCartLine() {
        int row = cartTable.getTable().getSelectedRow();
        if (row < 0) {
            return;
        }
        for (int i = row; i < cartCount - 1; i++) { // shift left
            cartIds[i] = cartIds[i + 1];
            cartQtys[i] = cartQtys[i + 1];
        }
        cartCount--;
        if (cartCount == 0) {
            cartStallId = null;
        }
        refreshCart();
    }

    private void clearCart() {
        cartCount = 0;
        cartStallId = null;
        refreshCart();
    }

    /** Shows the cart lines and the totals (using the service's preview). */
    private void refreshCart() {
        Object[][] rows = new Object[cartCount][];
        double subtotal = 0;
        for (int i = 0; i < cartCount; i++) {
            MenuItem m = app.getStore().findMenuItemById(cartIds[i]);
            String name = m == null ? cartIds[i] : m.getName();
            double line = m == null ? 0 : m.getPrice() * cartQtys[i];
            subtotal += line;
            rows[i] = new Object[]{name, cartQtys[i], String.format("%.2f", line)};
        }
        cartTable.setRows(rows);
        subtotalLabel.setText(String.format("Subtotal: RM %.2f", subtotal));
        discountLabel.setText(" ");
        totalLabel.setText(String.format("Total: RM %.2f", subtotal));
        if (cartCount == 0) {
            return;
        }
        try {
            Order preview = app.getOrders().previewOrder(student, cartStallId, cartArrayIds(), cartArrayQtys());
            if (preview.getDiscount() > 0) {
                discountLabel.setText(String.format("Promotion: -RM %.2f", preview.getDiscount()));
            }
            totalLabel.setText(String.format("Total: RM %.2f", preview.getTotal()));
        } catch (MakanQException e) {
            discountLabel.setText("<html><font color='#C92A2A'>" + e.getMessage() + "</font></html>");
        }
    }

    private String[] cartArrayIds() {
        String[] ids = new String[cartCount];
        for (int i = 0; i < cartCount; i++) {
            ids[i] = cartIds[i];
        }
        return ids;
    }

    private int[] cartArrayQtys() {
        int[] q = new int[cartCount];
        for (int i = 0; i < cartCount; i++) {
            q[i] = cartQtys[i];
        }
        return q;
    }

    /** Preview -> confirm -> place. Custom exceptions are shown in a dialog. */
    private void placeOrder() {
        if (cartCount == 0) {
            UiKit.showInfo(this, "Your cart is empty.");
            return;
        }
        try {
            Order preview = app.getOrders().previewOrder(student, cartStallId, cartArrayIds(), cartArrayQtys());
            StringBuilder sb = new StringBuilder("<html><b>Please confirm your order</b><br><br>");
            for (int i = 0; i < preview.getItemCount(); i++) {
                sb.append(preview.getItem(i).getQuantity()).append(" x ").append(preview.getItem(i).getItemName())
                        .append(String.format(" &nbsp; RM %.2f<br>", preview.getItem(i).getSubtotal()));
            }
            if (preview.getDiscount() > 0) {
                sb.append(String.format("<br>Promotion discount: -RM %.2f", preview.getDiscount()));
            }
            sb.append(String.format("<br><b>Total: RM %.2f</b></html>", preview.getTotal()));
            if (!UiKit.confirm(this, sb.toString())) {
                return;
            }
            Order placed = app.getOrders().placeOrder(student, cartStallId, cartArrayIds(), cartArrayQtys());
            Stall stall = app.getStore().findStallById(placed.getStallId());
            UiKit.showInfo(this, "<html><center>Order " + placed.getId() + " placed at " + stall.getName()
                    + "<br><br><font size='6' color='#D9480F'><b>Queue No. " + placed.getQueueNo()
                    + "</b></font><br><br>Total RM " + String.format("%.2f", placed.getTotal())
                    + "<br>Collect it when the status shows READY.</center></html>");
            clearCart();
            refreshAll();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    /** Renders each stall with its hours and an OPEN/CLOSED pill. */
    private class StallRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean isSelected, boolean cellHasFocus) {
            Stall s = (Stall) value;
            boolean open = s.isOpenAt(app.getClock().now().toLocalTime());
            JPanel p = new JPanel(new BorderLayout(6, 2));
            p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            p.setBackground(isSelected ? Theme.SELECTION : Theme.SURFACE);
            JLabel name = UiKit.label(s.getName());
            name.setFont(Theme.BODY_BOLD);
            JLabel info = UiKit.muted(s.getHoursText() + " · " + s.getLocation());
            JPanel text = UiKit.clear(new GridLayout(2, 1));
            text.add(name);
            text.add(info);
            p.add(text, BorderLayout.CENTER);
            p.add(new PillLabel(open ? "OPEN" : "CLOSED"), BorderLayout.EAST);
            return p;
        }
    }

    // =====================================================================
    // My Orders tab
    // =====================================================================

    private JPanel buildOrdersTab() {
        ordersTable = new TablePanel(new String[]{"ID", "Date & time", "Stall", "Queue", "Status", "Total (RM)", "Items"},
                "No orders yet - go grab some food!");
        UiKit.columnWidths(ordersTable.getTable(), 60, 130, 170, 50, 100, 80, 300);
        UiKit.usePills(ordersTable.getTable(), 4);
        ordersTable.getTable().getSelectionModel().addListSelectionListener(e -> updateCancelButton());

        cancelButton = UiKit.dangerButton("Cancel selected order");
        cancelButton.setEnabled(false);
        cancelButton.addActionListener(e -> cancelSelected());
        JButton refresh = UiKit.secondaryButton("Refresh");
        refresh.addActionListener(e -> refreshOrders());

        JPanel page = UiKit.card(new BorderLayout(0, 10));
        page.add(UiKit.row(UiKit.heading("My orders"), UiKit.muted("   Only PENDING orders can be cancelled.")),
                BorderLayout.NORTH);
        page.add(ordersTable, BorderLayout.CENTER);
        page.add(UiKit.row(cancelButton, refresh), BorderLayout.SOUTH);
        return page;
    }

    private void refreshOrders() {
        Object keep = ordersTable.selectedValue(0);
        Order[] orders = app.getOrders().getOrdersForStudent(student);
        Object[][] rows = new Object[orders.length][];
        for (int i = 0; i < orders.length; i++) {
            Order o = orders[i];
            Stall s = app.getStore().findStallById(o.getStallId());
            rows[i] = new Object[]{o.getId(), o.getCreatedAt().toString().replace('T', ' '),
                s == null ? o.getStallId() : s.getName(), o.getQueueNo(), o.getStatus().toString(),
                String.format("%.2f", o.getTotal()), o.getItemsSummary()};
        }
        ordersTable.setRows(rows);
        ordersTable.reselect(0, keep);
        updateCancelButton();
    }

    /** The Cancel button is enabled only for a selected PENDING order. */
    private void updateCancelButton() {
        Object status = ordersTable.selectedValue(4);
        cancelButton.setEnabled(OrderStatus.PENDING.toString().equals(status));
    }

    private void cancelSelected() {
        Object id = ordersTable.selectedValue(0);
        if (id == null || !UiKit.confirm(this, "Cancel order " + id + "?")) {
            return;
        }
        try {
            app.getOrders().cancelOrder(student, (String) id);
            UiKit.showInfo(this, "Order " + id + " cancelled. The stock has been returned.");
            refreshAll();
        } catch (MakanQException e) {
            UiKit.showError(this, e);
        }
    }

    // =====================================================================
    // Ask AI tab
    // =====================================================================

    private JPanel buildAiTab() {
        budgetSpinner.setFont(Theme.BODY);
        cravingField.setFont(Theme.BODY);
        JButton ask = UiKit.primaryButton("Ask MakanQ AI");
        ask.addActionListener(e -> askAi(ask));

        JPanel top = UiKit.card(new BorderLayout(0, 8));
        top.add(UiKit.heading("What should I eat?"), BorderLayout.NORTH);
        top.add(UiKit.row(UiKit.label("Budget RM"), budgetSpinner, UiKit.label("  Craving"), cravingField, ask),
                BorderLayout.CENTER);
        top.add(UiKit.muted("Uses the menus of stalls open right now. Works offline too (simple best-value pick)."),
                BorderLayout.SOUTH);

        aiText.setText("Tell MakanQ AI your budget and what you feel like, e.g. \"something spicy\" or \"light breakfast\".");
        JPanel result = UiKit.card(new BorderLayout(0, 8));
        result.add(UiKit.row(aiSource, aiNotice), BorderLayout.NORTH);
        result.add(UiKit.scroll(aiText), BorderLayout.CENTER);

        JPanel page = UiKit.clear(new BorderLayout(0, Theme.PAD));
        page.add(top, BorderLayout.NORTH);
        page.add(result, BorderLayout.CENTER);
        return page;
    }

    /** Runs the AI request in a SwingWorker so the window does not freeze. */
    private void askAi(JButton button) {
        final double budget = (Double) budgetSpinner.getValue();
        final String craving = cravingField.getText();
        button.setEnabled(false);
        aiSource.setStyleFor("");
        aiNotice.setText("Thinking...");
        aiText.setText("");
        new SwingWorker<AdviceResult, Void>() {
            @Override
            protected AdviceResult doInBackground() {
                return app.getMealAdvisor().recommend(student, budget, craving);
            }

            @Override
            protected void done() {
                button.setEnabled(true);
                try {
                    AdviceResult r = get();
                    aiSource.setStyleFor(r.getSourceLabel());
                    aiNotice.setText(r.getNotice().isEmpty() ? " " : "<html><font color='#B35C00'>"
                            + r.getNotice() + "</font></html>");
                    aiText.setText(r.getText());
                } catch (Exception e) {
                    aiNotice.setText("Something went wrong: " + e.getMessage());
                }
            }
        }.execute();
    }
}
