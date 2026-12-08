package makanq.data;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import makanq.model.MenuItem;
import makanq.model.Order;
import makanq.model.Promotion;
import makanq.model.Stall;
import makanq.model.StallOwner;
import makanq.model.User;

/**
 * Holds all application data in memory and saves/loads it to .txt files.
 *
 * NO Java Collections are used: every list is a plain array plus an int
 * counter (e.g. users[] + userCount). When an array is full, grow() copies it
 * into a bigger array with a loop.
 *
 * Files (one record per line, fields separated by |) live in the data folder:
 * users.txt, stalls.txt, menu.txt, orders.txt, promotions.txt
 */
public class DataStore {

    private static final int START_SIZE = 20;

    private final String folder;

    // ---------- plain arrays with separate counters ----------
    private User[] users = new User[START_SIZE];
    private int userCount = 0;

    private Stall[] stalls = new Stall[START_SIZE];
    private int stallCount = 0;

    private MenuItem[] menuItems = new MenuItem[START_SIZE];
    private int menuItemCount = 0;

    private Order[] orders = new Order[START_SIZE];
    private int orderCount = 0;

    private Promotion[] promotions = new Promotion[START_SIZE];
    private int promotionCount = 0;

    // messages about bad lines found while loading
    private String[] loadWarnings = new String[START_SIZE];
    private int warningCount = 0;

    /** Uses the default "data" folder next to the project. */
    public DataStore() {
        this("data");
    }

    /** @param folder folder where the .txt files are kept */
    public DataStore(String folder) {
        this.folder = folder;
    }

    // =====================================================================
    // Loading
    // =====================================================================

    /**
     * Loads every file. Creates the data folder and empty files if missing.
     * A line that cannot be parsed is skipped and reported, not fatal.
     */
    public void loadAll() {
        clearAll();
        File dir = new File(folder);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String[] lines;

        lines = readLines("users.txt");
        for (int i = 0; i < lines.length; i++) {
            try {
                addUser(User.fromFileString(lines[i]));
            } catch (RuntimeException e) {
                warn("users.txt", i + 1, e.getMessage());
            }
        }
        lines = readLines("stalls.txt");
        for (int i = 0; i < lines.length; i++) {
            try {
                addStall(Stall.fromFileString(lines[i]));
            } catch (RuntimeException e) {
                warn("stalls.txt", i + 1, e.getMessage());
            }
        }
        lines = readLines("menu.txt");
        for (int i = 0; i < lines.length; i++) {
            try {
                addMenuItem(MenuItem.fromFileString(lines[i]));
            } catch (RuntimeException e) {
                warn("menu.txt", i + 1, e.getMessage());
            }
        }
        lines = readLines("orders.txt");
        for (int i = 0; i < lines.length; i++) {
            try {
                addOrder(Order.fromFileString(lines[i]));
            } catch (RuntimeException e) {
                warn("orders.txt", i + 1, e.getMessage());
            }
        }
        lines = readLines("promotions.txt");
        for (int i = 0; i < lines.length; i++) {
            try {
                addPromotion(Promotion.fromFileString(lines[i]));
            } catch (RuntimeException e) {
                warn("promotions.txt", i + 1, e.getMessage());
            }
        }
    }

    /**
     * Reads all non-empty lines of a file into a String array.
     * Creates the file if it does not exist yet.
     */
    private String[] readLines(String fileName) {
        String[] lines = new String[START_SIZE];
        int count = 0;
        File file = new File(folder, fileName);
        try {
            if (!file.exists()) {
                file.createNewFile();
            }
        } catch (IOException e) {
            System.out.println("Could not create " + fileName + ": " + e.getMessage());
            return new String[0];
        }
        // try-with-resources closes the reader automatically
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                if (count == lines.length) { // grow the array by copying
                    String[] bigger = new String[lines.length * 2];
                    for (int i = 0; i < lines.length; i++) {
                        bigger[i] = lines[i];
                    }
                    lines = bigger;
                }
                lines[count] = line;
                count++;
            }
        } catch (IOException e) {
            System.out.println("Sorry, could not read " + fileName + ": " + e.getMessage());
        }
        // return an array of exactly the right size
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = lines[i];
        }
        return result;
    }

    /** Records a warning about a bad line (shown at startup). */
    private void warn(String file, int lineNo, String reason) {
        String msg = "Skipped " + file + " line " + lineNo + ": " + reason;
        System.out.println("[WARNING] " + msg);
        if (warningCount == loadWarnings.length) {
            String[] bigger = new String[loadWarnings.length * 2];
            for (int i = 0; i < loadWarnings.length; i++) {
                bigger[i] = loadWarnings[i];
            }
            loadWarnings = bigger;
        }
        loadWarnings[warningCount++] = msg;
    }

    /** Empties every array (used before loading). */
    private void clearAll() {
        users = new User[START_SIZE];
        userCount = 0;
        stalls = new Stall[START_SIZE];
        stallCount = 0;
        menuItems = new MenuItem[START_SIZE];
        menuItemCount = 0;
        orders = new Order[START_SIZE];
        orderCount = 0;
        promotions = new Promotion[START_SIZE];
        promotionCount = 0;
        loadWarnings = new String[START_SIZE];
        warningCount = 0;
    }

    // =====================================================================
    // Saving
    // =====================================================================

    /** Writes one String array to a file, one line per element. */
    private void writeLines(String fileName, String[] lines, int count) {
        File dir = new File(folder);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        try (PrintWriter out = new PrintWriter(new FileWriter(new File(folder, fileName)))) {
            for (int i = 0; i < count; i++) {
                out.println(lines[i]);
            }
        } catch (IOException e) {
            System.out.println("Sorry, could not save " + fileName + ": " + e.getMessage());
        }
    }

    public void saveUsers() {
        String[] lines = new String[userCount];
        for (int i = 0; i < userCount; i++) {
            lines[i] = users[i].toFileString();
        }
        writeLines("users.txt", lines, userCount);
    }

    public void saveStalls() {
        String[] lines = new String[stallCount];
        for (int i = 0; i < stallCount; i++) {
            lines[i] = stalls[i].toFileString();
        }
        writeLines("stalls.txt", lines, stallCount);
    }

    public void saveMenu() {
        String[] lines = new String[menuItemCount];
        for (int i = 0; i < menuItemCount; i++) {
            lines[i] = menuItems[i].toFileString();
        }
        writeLines("menu.txt", lines, menuItemCount);
    }

    public void saveOrders() {
        String[] lines = new String[orderCount];
        for (int i = 0; i < orderCount; i++) {
            lines[i] = orders[i].toFileString();
        }
        writeLines("orders.txt", lines, orderCount);
    }

    public void savePromotions() {
        String[] lines = new String[promotionCount];
        for (int i = 0; i < promotionCount; i++) {
            lines[i] = promotions[i].toFileString();
        }
        writeLines("promotions.txt", lines, promotionCount);
    }

    /** Saves every file. */
    public void saveAll() {
        saveUsers();
        saveStalls();
        saveMenu();
        saveOrders();
        savePromotions();
    }

    // =====================================================================
    // Adding (with array growth) and removing (shift left)
    // =====================================================================

    public void addUser(User u) {
        if (userCount == users.length) {
            User[] bigger = new User[users.length * 2];
            for (int i = 0; i < userCount; i++) {
                bigger[i] = users[i];
            }
            users = bigger;
        }
        users[userCount++] = u;
    }

    public void addStall(Stall s) {
        if (stallCount == stalls.length) {
            Stall[] bigger = new Stall[stalls.length * 2];
            for (int i = 0; i < stallCount; i++) {
                bigger[i] = stalls[i];
            }
            stalls = bigger;
        }
        stalls[stallCount++] = s;
    }

    public void addMenuItem(MenuItem m) {
        if (menuItemCount == menuItems.length) {
            MenuItem[] bigger = new MenuItem[menuItems.length * 2];
            for (int i = 0; i < menuItemCount; i++) {
                bigger[i] = menuItems[i];
            }
            menuItems = bigger;
        }
        menuItems[menuItemCount++] = m;
    }

    public void addOrder(Order o) {
        if (orderCount == orders.length) {
            Order[] bigger = new Order[orders.length * 2];
            for (int i = 0; i < orderCount; i++) {
                bigger[i] = orders[i];
            }
            orders = bigger;
        }
        orders[orderCount++] = o;
    }

    public void addPromotion(Promotion p) {
        if (promotionCount == promotions.length) {
            Promotion[] bigger = new Promotion[promotions.length * 2];
            for (int i = 0; i < promotionCount; i++) {
                bigger[i] = promotions[i];
            }
            promotions = bigger;
        }
        promotions[promotionCount++] = p;
    }

    /**
     * Removes a user by ID by shifting the later elements one place left.
     *
     * @return true if a user was removed
     */
    public boolean removeUser(String id) {
        for (int i = 0; i < userCount; i++) {
            if (users[i].getId().equals(id)) {
                for (int j = i; j < userCount - 1; j++) {
                    users[j] = users[j + 1];
                }
                users[--userCount] = null;
                return true;
            }
        }
        return false;
    }

    public boolean removeStall(String id) {
        for (int i = 0; i < stallCount; i++) {
            if (stalls[i].getId().equals(id)) {
                for (int j = i; j < stallCount - 1; j++) {
                    stalls[j] = stalls[j + 1];
                }
                stalls[--stallCount] = null;
                return true;
            }
        }
        return false;
    }

    public boolean removeMenuItem(String id) {
        for (int i = 0; i < menuItemCount; i++) {
            if (menuItems[i].getId().equals(id)) {
                for (int j = i; j < menuItemCount - 1; j++) {
                    menuItems[j] = menuItems[j + 1];
                }
                menuItems[--menuItemCount] = null;
                return true;
            }
        }
        return false;
    }

    public boolean removePromotion(String id) {
        for (int i = 0; i < promotionCount; i++) {
            if (promotions[i].getId().equals(id)) {
                for (int j = i; j < promotionCount - 1; j++) {
                    promotions[j] = promotions[j + 1];
                }
                promotions[--promotionCount] = null;
                return true;
            }
        }
        return false;
    }

    // =====================================================================
    // Lookup helpers (linear search with loops)
    // =====================================================================

    public User findUserById(String id) {
        for (int i = 0; i < userCount; i++) {
            if (users[i].getId().equals(id)) {
                return users[i];
            }
        }
        return null;
    }

    /** Usernames are compared ignoring upper/lower case. */
    public User findUserByUsername(String username) {
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUsername().equalsIgnoreCase(username.trim())) {
                return users[i];
            }
        }
        return null;
    }

    public Stall findStallById(String id) {
        for (int i = 0; i < stallCount; i++) {
            if (stalls[i].getId().equalsIgnoreCase(id.trim())) {
                return stalls[i];
            }
        }
        return null;
    }

    public MenuItem findMenuItemById(String id) {
        for (int i = 0; i < menuItemCount; i++) {
            if (menuItems[i].getId().equalsIgnoreCase(id.trim())) {
                return menuItems[i];
            }
        }
        return null;
    }

    public Order findOrderById(String id) {
        for (int i = 0; i < orderCount; i++) {
            if (orders[i].getId().equalsIgnoreCase(id.trim())) {
                return orders[i];
            }
        }
        return null;
    }

    public Promotion findPromotionById(String id) {
        for (int i = 0; i < promotionCount; i++) {
            if (promotions[i].getId().equalsIgnoreCase(id.trim())) {
                return promotions[i];
            }
        }
        return null;
    }

    /** @return the owner account linked to a stall, or null */
    public StallOwner findOwnerOfStall(String stallId) {
        for (int i = 0; i < userCount; i++) {
            if (users[i] instanceof StallOwner && ((StallOwner) users[i]).getStallId().equals(stallId)) {
                return (StallOwner) users[i];
            }
        }
        return null;
    }

    /**
     * @return a new array holding only the menu items of one stall.
     * We count first, then fill an array of exactly that size.
     */
    public MenuItem[] getMenuForStall(String stallId) {
        int n = 0;
        for (int i = 0; i < menuItemCount; i++) {
            if (menuItems[i].getStallId().equals(stallId)) {
                n++;
            }
        }
        MenuItem[] result = new MenuItem[n];
        int k = 0;
        for (int i = 0; i < menuItemCount; i++) {
            if (menuItems[i].getStallId().equals(stallId)) {
                result[k++] = menuItems[i];
            }
        }
        return result;
    }

    /** @return orders of one stall, newest first */
    public Order[] getOrdersForStall(String stallId) {
        int n = 0;
        for (int i = 0; i < orderCount; i++) {
            if (orders[i].getStallId().equals(stallId)) {
                n++;
            }
        }
        Order[] result = new Order[n];
        int k = 0;
        for (int i = orderCount - 1; i >= 0; i--) { // loop backwards = newest first
            if (orders[i].getStallId().equals(stallId)) {
                result[k++] = orders[i];
            }
        }
        return result;
    }

    /** @return orders of one student, newest first */
    public Order[] getOrdersForStudent(String studentId) {
        int n = 0;
        for (int i = 0; i < orderCount; i++) {
            if (orders[i].getStudentId().equals(studentId)) {
                n++;
            }
        }
        Order[] result = new Order[n];
        int k = 0;
        for (int i = orderCount - 1; i >= 0; i--) {
            if (orders[i].getStudentId().equals(studentId)) {
                result[k++] = orders[i];
            }
        }
        return result;
    }

    // =====================================================================
    // ID generation: finds the highest number used so far and adds 1
    // =====================================================================

    /** Reads the number part of an ID such as "M012" -> 12. */
    private int numberPart(String id) {
        try {
            return Integer.parseInt(id.substring(1));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    public String nextUserId() {
        int max = 0;
        for (int i = 0; i < userCount; i++) {
            max = Math.max(max, numberPart(users[i].getId()));
        }
        return String.format("U%03d", max + 1);
    }

    public String nextStallId() {
        int max = 0;
        for (int i = 0; i < stallCount; i++) {
            max = Math.max(max, numberPart(stalls[i].getId()));
        }
        return String.format("S%03d", max + 1);
    }

    public String nextMenuItemId() {
        int max = 0;
        for (int i = 0; i < menuItemCount; i++) {
            max = Math.max(max, numberPart(menuItems[i].getId()));
        }
        return String.format("M%03d", max + 1);
    }

    public String nextOrderId() {
        int max = 0;
        for (int i = 0; i < orderCount; i++) {
            max = Math.max(max, numberPart(orders[i].getId()));
        }
        return String.format("O%04d", max + 1);
    }

    public String nextPromotionId() {
        int max = 0;
        for (int i = 0; i < promotionCount; i++) {
            max = Math.max(max, numberPart(promotions[i].getId()));
        }
        return String.format("P%03d", max + 1);
    }

    // =====================================================================
    // Getters: element by index + counter (callers loop 0..count-1)
    // =====================================================================

    public int getUserCount() {
        return userCount;
    }

    public User getUser(int i) {
        return users[i];
    }

    public int getStallCount() {
        return stallCount;
    }

    public Stall getStall(int i) {
        return stalls[i];
    }

    public int getMenuItemCount() {
        return menuItemCount;
    }

    public MenuItem getMenuItem(int i) {
        return menuItems[i];
    }

    public int getOrderCount() {
        return orderCount;
    }

    public Order getOrder(int i) {
        return orders[i];
    }

    public int getPromotionCount() {
        return promotionCount;
    }

    public Promotion getPromotion(int i) {
        return promotions[i];
    }

    public int getWarningCount() {
        return warningCount;
    }

    public String getWarning(int i) {
        return loadWarnings[i];
    }

    public String getFolder() {
        return folder;
    }
}
