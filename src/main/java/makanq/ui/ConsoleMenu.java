package makanq.ui;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import makanq.ai.AdviceResult;
import makanq.ai.Suggestion;
import makanq.exception.InvalidInputException;
import makanq.exception.MakanQException;
import makanq.model.Admin;
import makanq.model.MenuItem;
import makanq.model.Order;
import makanq.model.OrderStatus;
import makanq.model.Promotion;
import makanq.model.Stall;
import makanq.model.StallOwner;
import makanq.model.Student;
import makanq.model.User;
import makanq.service.AdminService;
import makanq.service.AppContext;

/**
 * Text (console) version of MakanQ using a Scanner.
 * It contains NO business rules: it only reads input, calls the services
 * from AppContext and prints the results. Custom exceptions thrown by the
 * services are caught here and shown as friendly messages.
 */
public class ConsoleMenu {

    private final AppContext app;
    private final InputHelper in;

    public ConsoleMenu(AppContext app, InputHelper in) {
        this.app = app;
        this.in = in;
    }

    /** Main loop: 1 Login, 2 Register, 0 Exit. */
    public void run() {
        printBanner();
        while (true) {
            System.out.println("\n===== MAIN MENU =====");
            System.out.println("1. Login");
            System.out.println("2. Register (students only)");
            System.out.println("0. Exit");
            int choice = in.readInt("Choose: ", 0, 2);
            if (choice == 0) {
                System.out.println("Terima kasih! Goodbye.");
                return;
            } else if (choice == 1) {
                login();
            } else {
                register();
            }
        }
    }

    private void printBanner() {
        System.out.println("==============================================");
        System.out.println("   MakanQ - Campus Food-Stall Ordering System ");
        System.out.println("   Pre-order, skip the queue, waste less food ");
        System.out.println("==============================================");
        if (app.getClock().isDemoTime()) {
            System.out.println("(Demo clock active: time is " + app.getClock().now().toLocalTime() + ")");
        }
    }

    private void login() {
        String username = in.readNonEmpty("Username: ");
        String password = in.readNonEmpty("Password: ");
        try {
            User user = app.getAuth().login(username, password);
            System.out.println("\n" + user.getWelcomeMessage());
            userMenu(user);
        } catch (MakanQException e) {
            System.out.println("Login failed: " + e.getMessage());
        }
    }

    private void register() {
        System.out.println("\n--- Student registration ---");
        String username = in.readNonEmpty("Choose a username (3-20 letters/digits): ");
        String password = in.readNonEmpty("Choose a password (6+ characters): ");
        String name = in.readNonEmpty("Full name: ");
        String matric = in.readNonEmpty("Matric number: ");
        try {
            Student s = app.getAuth().registerStudent(username, password, name, matric);
            System.out.println("Registered! You can now log in as '" + s.getUsername() + "'.");
        } catch (MakanQException e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
    }

    /**
     * Polymorphism: user.getMenuOptions() returns a different menu for each
     * subclass, and we route to the right handler based on the role.
     */
    private void userMenu(User user) {
        while (true) {
            System.out.println("\n===== " + user.getRole() + " MENU (" + user.getUsername() + ") =====");
            String[] options = user.getMenuOptions();
            for (int i = 0; i < options.length; i++) {
                System.out.println(options[i]);
            }
            int choice = in.readInt("Choose: ", 0, options.length - 1);
            if (choice == 0) {
                System.out.println("Logged out.");
                return;
            }
            switch (user.getRole()) {
                case "STUDENT":
                    studentAction((Student) user, choice);
                    break;
                case "OWNER":
                    ownerAction((StallOwner) user, choice);
                    break;
                case "ADMIN":
                    adminAction((Admin) user, choice);
                    break;
                default:
                    System.out.println("Unknown role.");
            }
        }
    }

    // =====================================================================
    // STUDENT
    // =====================================================================

    private void studentAction(Student s, int choice) {
        switch (choice) {
            case 1:
                browseStalls();
                break;
            case 2:
                placeOrder(s);
                break;
            case 3:
                printOrders(app.getOrders().getOrdersForStudent(s), true);
                in.pause();
                break;
            case 4:
                cancelOrder(s);
                break;
            case 5:
                askMealAI(s);
                break;
            default:
                break;
        }
    }

    private void browseStalls() {
        Stall stall = chooseStall(false);
        if (stall != null) {
            printMenuTable(app.getMenu().listMenu(stall.getId()));
            in.pause();
        }
    }

    /**
     * Lists stalls and lets the user pick one by number.
     *
     * @param openOnly true to list only stalls open right now
     * @return the chosen stall, or null for "back"
     */
    private Stall chooseStall(boolean openOnly) {
        Stall[] all = app.getAdmin().listStalls();
        Stall[] shown = new Stall[all.length];
        int count = 0;
        LocalTime now = app.getClock().now().toLocalTime();
        System.out.println();
        System.out.printf("%-3s %-26s %-20s %-12s %s%n", "No", "Stall", "Location", "Hours", "Status");
        for (int i = 0; i < all.length; i++) {
            boolean open = all[i].isOpenAt(now);
            if (openOnly && !open) {
                continue;
            }
            shown[count] = all[i];
            count++;
            System.out.printf("%-3d %-26s %-20s %-12s %s%n", count, all[i].getName(), all[i].getLocation(),
                    all[i].getHoursText(), open ? "OPEN" : "CLOSED");
        }
        if (count == 0) {
            System.out.println(openOnly ? "No stalls are open right now (" + now + ")." : "No stalls yet.");
            return null;
        }
        int pick = in.readInt("Choose stall (0 = back): ", 0, count);
        return pick == 0 ? null : shown[pick - 1];
    }

    /** Prints a numbered menu table with price, stock and promotion tag. */
    private void printMenuTable(MenuItem[] menu) {
        System.out.printf("%n%-3s %-26s %-8s %9s %6s  %s%n", "No", "Item", "Type", "Price", "Stock", "Promo");
        for (int i = 0; i < menu.length; i++) {
            MenuItem m = menu[i];
            Promotion p = app.getPromotions().getActivePromotionFor(m.getId());
            String tag = p == null ? "" : p.getPercentOff() + "% OFF";
            if (!m.isAvailable()) {
                tag = "(unavailable)";
            }
            System.out.printf("%-3d %-26s %-8s RM%7.2f %6d  %s%n", i + 1, m.getName(), m.getCategory(),
                    m.getPrice(), m.getStock(), tag);
        }
        if (menu.length == 0) {
            System.out.println("(no items yet)");
        }
    }

    /**
     * Place-order flow: pick open stall -> add items in a loop -> receipt
     * preview -> confirm -> queue number.
     */
    private void placeOrder(Student s) {
        Stall stall = chooseStall(true);
        if (stall == null) {
            return;
        }
        MenuItem[] menu = app.getMenu().listMenu(stall.getId());
        printMenuTable(menu);
        if (menu.length == 0) {
            return;
        }
        // the cart: two parallel arrays + a counter
        String[] ids = new String[10];
        int[] qtys = new int[10];
        int lines = 0;
        int totalQty = 0;
        while (lines < 10 && totalQty < Order.MAX_TOTAL_QTY) {
            int pick = in.readInt("Item number to add (0 = done): ", 0, menu.length);
            if (pick == 0) {
                break;
            }
            int qty = in.readInt("Quantity: ", 1, Order.MAX_TOTAL_QTY);
            ids[lines] = menu[pick - 1].getId();
            qtys[lines] = qty;
            lines++;
            totalQty += qty;
            System.out.println("  Added " + qty + " x " + menu[pick - 1].getName() + "  (cart: " + totalQty + " items)");
        }
        if (lines == 0) {
            System.out.println("Cart is empty - order cancelled.");
            return;
        }
        // copy cart to exact-size arrays
        String[] cartIds = new String[lines];
        int[] cartQtys = new int[lines];
        for (int i = 0; i < lines; i++) {
            cartIds[i] = ids[i];
            cartQtys[i] = qtys[i];
        }
        try {
            Order preview = app.getOrders().previewOrder(s, stall.getId(), cartIds, cartQtys);
            printReceipt(preview, stall, false);
            if (!in.readYesNo("Confirm order?")) {
                System.out.println("Order not placed.");
                return;
            }
            Order placed = app.getOrders().placeOrder(s, stall.getId(), cartIds, cartQtys);
            printReceipt(placed, stall, true);
        } catch (MakanQException e) {
            System.out.println("Cannot place order: " + e.getMessage());
        }
    }

    private void printReceipt(Order o, Stall stall, boolean placed) {
        System.out.println("\n---------- " + (placed ? "RECEIPT" : "ORDER PREVIEW") + " ----------");
        System.out.println(stall.getName());
        for (int i = 0; i < o.getItemCount(); i++) {
            System.out.println("  " + o.getItem(i));
        }
        System.out.printf("  %-29s RM%6.2f%n", "Subtotal", o.getSubtotal());
        if (o.getDiscount() > 0) {
            System.out.printf("  %-29s-RM%6.2f%n", "Promotion discount", o.getDiscount());
        }
        System.out.printf("  %-29s RM%6.2f%n", "TOTAL", o.getTotal());
        if (placed) {
            System.out.println("  Order ID: " + o.getId() + "    QUEUE NUMBER: " + o.getQueueNo());
            System.out.println("  We'll prepare it - collect when it shows READY.");
        }
        System.out.println("------------------------------------");
    }

    /** Prints a table of orders. */
    private void printOrders(Order[] orders, boolean showStall) {
        if (orders.length == 0) {
            System.out.println("No orders yet.");
            return;
        }
        System.out.printf("%n%-6s %-16s %-4s %-10s %8s  %s%n", "ID", "Date", "Q", "Status", "Total", "Items");
        int limit = Math.min(orders.length, 30);
        for (int i = 0; i < limit; i++) {
            Order o = orders[i];
            String stallText = "";
            if (showStall) {
                Stall st = app.getStore().findStallById(o.getStallId());
                stallText = " @ " + (st == null ? o.getStallId() : st.getName());
            }
            System.out.printf("%-6s %-16s %-4d %-10s RM%6.2f  %s%s%n", o.getId(),
                    o.getCreatedAt().toString().replace('T', ' '), o.getQueueNo(), o.getStatus(),
                    o.getTotal(), o.getItemsSummary(), stallText);
        }
        if (orders.length > limit) {
            System.out.println("... showing newest " + limit + " of " + orders.length + " orders.");
        }
    }

    private void cancelOrder(Student s) {
        Order[] mine = app.getOrders().getOrdersForStudent(s);
        int pending = 0;
        for (int i = 0; i < mine.length; i++) {
            if (mine[i].getStatus() == OrderStatus.PENDING) {
                pending++;
                System.out.println("  " + mine[i]);
            }
        }
        if (pending == 0) {
            System.out.println("You have no PENDING orders to cancel.");
            return;
        }
        String id = in.readNonEmpty("Order ID to cancel: ");
        try {
            app.getOrders().cancelOrder(s, id);
            System.out.println("Order " + id.toUpperCase() + " cancelled and stock returned.");
        } catch (MakanQException e) {
            System.out.println("Cannot cancel: " + e.getMessage());
        }
    }

    private void askMealAI(Student s) {
        double budget = in.readDouble("Your budget in RM: ", 1, 100);
        String craving = in.readLine("What do you feel like eating? (optional): ");
        System.out.println("Thinking...");
        AdviceResult r = app.getMealAdvisor().recommend(s, budget, craving);
        printAdvice(r);
        in.pause();
    }

    private void printAdvice(AdviceResult r) {
        System.out.println("\n[" + r.getSourceLabel() + "]");
        if (!r.getNotice().isEmpty()) {
            System.out.println("NOTE: " + r.getNotice());
        }
        System.out.println(r.getText());
    }

    // =====================================================================
    // STALL OWNER
    // =====================================================================

    private void ownerAction(StallOwner owner, int choice) {
        if (app.getStore().findStallById(owner.getStallId()) == null) {
            System.out.println("Your account is not linked to a stall yet. Please contact the admin.");
            return;
        }
        switch (choice) {
            case 1:
                manageMenu(owner);
                break;
            case 2:
                viewStallOrders(owner);
                break;
            case 3:
                updateOrderStatus(owner);
                break;
            case 4:
                salesReport(owner);
                break;
            case 5:
                aiSuggestions(owner);
                break;
            case 6:
                managePromotions(owner);
                break;
            default:
                break;
        }
    }

    private void manageMenu(StallOwner owner) {
        while (true) {
            MenuItem[] menu = app.getMenu().listMenu(owner.getStallId());
            System.out.printf("%n%-5s %-26s %-8s %9s %6s %6s %s%n", "ID", "Item", "Type", "Price", "Stock", "Quota", "Avail");
            for (int i = 0; i < menu.length; i++) {
                MenuItem m = menu[i];
                System.out.printf("%-5s %-26s %-8s RM%7.2f %6d %6d %s%n", m.getId(), m.getName(), m.getCategory(),
                        m.getPrice(), m.getStock(), m.getDailyQuota(), m.isAvailable() ? "yes" : "no");
            }
            System.out.println("\n1. Add item  2. Edit item  3. Remove item  4. Set stock  5. Restock all (new day)  0. Back");
            int c = in.readInt("Choose: ", 0, 5);
            if (c == 0) {
                return;
            }
            try {
                if (c == 1) {
                    String name = in.readNonEmpty("Name: ");
                    String cat = in.readNonEmpty("Category (e.g. Rice, Drink): ");
                    double price = in.readDouble("Price RM: ", 0.01, 1000);
                    int quota = in.readInt("Portions prepared per day: ", 1, 9999);
                    MenuItem m = app.getMenu().addItem(owner, name, cat, price, quota);
                    System.out.println("Added " + m.getId() + ".");
                } else if (c == 2) {
                    String id = in.readNonEmpty("Item ID: ");
                    MenuItem m = app.getStore().findMenuItemById(id);
                    if (m == null) {
                        throw new InvalidInputException("No item with ID " + id + ".");
                    }
                    System.out.println("Press Enter to keep the current value.");
                    String name = keep(in.readLine("Name [" + m.getName() + "]: "), m.getName());
                    String cat = keep(in.readLine("Category [" + m.getCategory() + "]: "), m.getCategory());
                    double price = parseOr(in.readLine("Price [" + m.getPrice() + "]: "), m.getPrice());
                    int quota = (int) parseOr(in.readLine("Daily quota [" + m.getDailyQuota() + "]: "), m.getDailyQuota());
                    boolean avail = in.readYesNo("Available?");
                    app.getMenu().updateItem(owner, id, name, cat, price, quota, avail);
                    System.out.println("Item updated.");
                } else if (c == 3) {
                    String id = in.readNonEmpty("Item ID to remove: ");
                    if (in.readYesNo("Really remove " + id + "?")) {
                        app.getMenu().removeItem(owner, id);
                        System.out.println("Removed.");
                    }
                } else if (c == 4) {
                    String id = in.readNonEmpty("Item ID: ");
                    int stock = in.readInt("New stock: ", 0, 9999);
                    app.getMenu().setStock(owner, id, stock);
                    System.out.println("Stock updated.");
                } else {
                    int n = app.getMenu().restockAll(owner);
                    System.out.println(n + " item(s) restocked to their daily quota.");
                }
            } catch (MakanQException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private String keep(String typed, String current) {
        return typed.isEmpty() ? current : typed;
    }

    /** Parses a number; empty text keeps the old value. Bad text throws InvalidInputException. */
    private double parseOr(String typed, double current) throws InvalidInputException {
        if (typed.isEmpty()) {
            return current;
        }
        try {
            return Double.parseDouble(typed);
        } catch (NumberFormatException e) {
            throw new InvalidInputException("'" + typed + "' is not a number.");
        }
    }

    private void viewStallOrders(StallOwner owner) {
        System.out.println("Filter: 1. Active (pending/preparing/ready)  2. All  3. PENDING  4. PREPARING  5. READY  6. COLLECTED  7. CANCELLED");
        int f = in.readInt("Choose: ", 1, 7);
        Order[] list;
        if (f == 1) {
            list = app.getOrders().getActiveOrdersForStall(owner.getStallId());
        } else if (f == 2) {
            list = app.getOrders().getOrdersForStall(owner.getStallId(), null);
        } else {
            list = app.getOrders().getOrdersForStall(owner.getStallId(), OrderStatus.values()[f - 3]);
        }
        printOrders(list, false);
        in.pause();
    }

    private void updateOrderStatus(StallOwner owner) {
        Order[] active = app.getOrders().getActiveOrdersForStall(owner.getStallId());
        printOrders(active, false);
        if (active.length == 0) {
            return;
        }
        String id = in.readNonEmpty("Order ID: ");
        System.out.println("1. Move to next status  2. Reject (cancel, PENDING only)  0. Back");
        int c = in.readInt("Choose: ", 0, 2);
        try {
            if (c == 1) {
                OrderStatus next = app.getOrders().advanceStatus(owner, id);
                System.out.println("Order " + id.toUpperCase() + " is now " + next + ".");
            } else if (c == 2) {
                app.getOrders().updateStatus(owner, id, OrderStatus.CANCELLED);
                System.out.println("Order " + id.toUpperCase() + " rejected; stock returned.");
            }
        } catch (MakanQException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void salesReport(StallOwner owner) {
        System.out.println("Period: 1. Today  2. Last 7 days  3. Last 14 days");
        int p = in.readInt("Choose: ", 1, 3);
        LocalDate today = app.getClock().today();
        LocalDate from = p == 1 ? today : today.minusDays(p == 2 ? 6 : 13);
        String report = app.getReports().buildStallReport(owner.getStallId(), from, today);
        System.out.println("\n" + report);
        saveReportPrompt("sales_" + owner.getStallId(), report);
    }

    private void saveReportPrompt(String baseName, String report) {
        if (in.readYesNo("Save this report to a file?")) {
            try {
                String path = app.getReports().saveReport(baseName, report);
                System.out.println("Saved to " + path);
            } catch (IOException e) {
                System.out.println("Could not save report: " + e.getMessage());
            }
        }
    }

    private void aiSuggestions(StallOwner owner) {
        System.out.println("Analysing the last 14 days of sales and asking MakanQ AI... (Thinking...)");
        AdviceResult r = app.getPromotionAdvisor().getAdvice(owner);
        printAdvice(r);
        Suggestion[] list = r.getSuggestions();
        if (list.length == 0) {
            in.pause();
            return;
        }
        System.out.println("\nSmart-rule suggestions you can apply:");
        for (int i = 0; i < list.length; i++) {
            System.out.println((i + 1) + ". " + list[i]);
        }
        int pick = in.readInt("Turn a suggestion into a promotion? Enter number (0 = no): ", 0, list.length);
        if (pick == 0) {
            return;
        }
        Suggestion s = list[pick - 1];
        if (in.readYesNo("Create " + s.getActionText() + "?")) {
            try {
                Promotion p = app.getPromotionAdvisor().createFromSuggestion(owner, s);
                System.out.println("Promotion " + p.getId() + " created: " + p);
            } catch (MakanQException e) {
                System.out.println("Cannot create promotion: " + e.getMessage());
            }
        }
    }

    private void managePromotions(StallOwner owner) {
        while (true) {
            Promotion[] list = app.getPromotions().listForStall(owner.getStallId());
            System.out.println();
            if (list.length == 0) {
                System.out.println("No promotions yet.");
            }
            for (int i = 0; i < list.length; i++) {
                MenuItem m = app.getStore().findMenuItemById(list[i].getMenuItemId());
                System.out.printf("%-9s %-24s %s%n", app.getPromotions().statusOf(list[i]),
                        m == null ? "?" : m.getName(), list[i]);
            }
            System.out.println("\n1. Create promotion  2. Remove promotion  0. Back");
            int c = in.readInt("Choose: ", 0, 2);
            if (c == 0) {
                return;
            }
            try {
                if (c == 1) {
                    String itemId = in.readNonEmpty("Item ID: ");
                    int pct = in.readInt("Discount % (1-50): ", 1, 50);
                    boolean tomorrow = in.readInt("Day: 1. Today  2. Tomorrow : ", 1, 2) == 2;
                    LocalTime start = AdminService.parseTime(in.readNonEmpty("Start time (HH:mm): "), "Start time");
                    LocalTime end = AdminService.parseTime(in.readNonEmpty("End time (HH:mm): "), "End time");
                    LocalDate day = app.getClock().today().plusDays(tomorrow ? 1 : 0);
                    LocalDateTime s = day.atTime(start);
                    LocalDateTime e = day.atTime(end);
                    Promotion p = app.getPromotions().createPromotion(owner, itemId, pct, s, e, false, 0);
                    System.out.println("Created " + p.getId() + ".");
                } else {
                    String id = in.readNonEmpty("Promotion ID to remove: ");
                    app.getPromotions().removePromotion(owner, id);
                    System.out.println("Removed.");
                }
            } catch (MakanQException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // =====================================================================
    // ADMIN
    // =====================================================================

    private void adminAction(Admin admin, int choice) {
        switch (choice) {
            case 1:
                manageStalls();
                break;
            case 2:
                manageOwners();
                break;
            case 3:
                String summary = app.getReports().campusSummary();
                System.out.println("\n" + summary);
                saveReportPrompt("campus_summary", summary);
                break;
            default:
                break;
        }
    }

    private void manageStalls() {
        while (true) {
            Stall[] stalls = app.getAdmin().listStalls();
            System.out.printf("%n%-5s %-28s %-20s %-12s %s%n", "ID", "Name", "Location", "Hours", "Owner");
            for (int i = 0; i < stalls.length; i++) {
                User owner = app.getStore().findUserById(stalls[i].getOwnerId());
                System.out.printf("%-5s %-28s %-20s %-12s %s%n", stalls[i].getId(), stalls[i].getName(),
                        stalls[i].getLocation(), stalls[i].getHoursText(), owner == null ? "(none)" : owner.getUsername());
            }
            System.out.println("\n1. Add stall  2. Change hours  3. Remove stall  0. Back");
            int c = in.readInt("Choose: ", 0, 3);
            if (c == 0) {
                return;
            }
            try {
                if (c == 1) {
                    String name = in.readNonEmpty("Stall name: ");
                    String loc = in.readNonEmpty("Location: ");
                    String open = in.readNonEmpty("Opening time (HH:mm): ");
                    String close = in.readNonEmpty("Closing time (HH:mm): ");
                    Stall s = app.getAdmin().addStall(name, loc, open, close);
                    System.out.println("Added stall " + s.getId() + ". Add an owner for it in 'Manage stall owners'.");
                } else if (c == 2) {
                    String id = in.readNonEmpty("Stall ID: ");
                    String open = in.readNonEmpty("New opening time (HH:mm): ");
                    String close = in.readNonEmpty("New closing time (HH:mm): ");
                    app.getAdmin().updateStallHours(id, open, close);
                    System.out.println("Hours updated.");
                } else {
                    String id = in.readNonEmpty("Stall ID to remove: ");
                    if (in.readYesNo("This also removes its menu. Continue?")) {
                        app.getAdmin().removeStall(id);
                        System.out.println("Stall removed.");
                    }
                }
            } catch (MakanQException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void manageOwners() {
        while (true) {
            StallOwner[] owners = app.getAdmin().listOwners();
            System.out.printf("%n%-5s %-12s %-28s %s%n", "ID", "Username", "Name", "Stall");
            for (int i = 0; i < owners.length; i++) {
                Stall s = app.getStore().findStallById(owners[i].getStallId());
                System.out.printf("%-5s %-12s %-28s %s%n", owners[i].getId(), owners[i].getUsername(),
                        owners[i].getFullName(), s == null ? "(none)" : s.getName());
            }
            System.out.println("\n1. Add stall owner  2. Remove stall owner  0. Back");
            int c = in.readInt("Choose: ", 0, 2);
            if (c == 0) {
                return;
            }
            try {
                if (c == 1) {
                    String user = in.readNonEmpty("Username: ");
                    String pass = in.readNonEmpty("Password (6+ chars): ");
                    String name = in.readNonEmpty("Full name: ");
                    String stallId = in.readNonEmpty("Stall ID: ");
                    StallOwner o = app.getAdmin().addOwner(user, pass, name, stallId);
                    System.out.println("Created owner " + o.getId() + ".");
                } else {
                    String id = in.readNonEmpty("Owner user ID (e.g. U003): ");
                    if (in.readYesNo("Remove owner " + id + "?")) {
                        app.getAdmin().removeOwner(id);
                        System.out.println("Owner removed.");
                    }
                }
            } catch (MakanQException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
}
