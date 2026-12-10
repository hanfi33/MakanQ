package makanq.data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Random;
import makanq.model.Admin;
import makanq.model.MenuItem;
import makanq.model.Order;
import makanq.model.OrderItem;
import makanq.model.OrderStatus;
import makanq.model.Promotion;
import makanq.model.Stall;
import makanq.model.StallOwner;
import makanq.model.Student;

/**
 * Fills the data folder with realistic demo data for a Malaysian campus:
 * 1 admin, 3 stall owners, 5 students, 3 stalls, 21 menu items, about two
 * weeks of order history and 1 active promotion.
 *
 * The order history has clear patterns for the AI feature:
 *   - lunch rush 12:00-14:00
 *   - star items that sell out and are rising (Nasi Lemak Biasa, Roti Canai, Karipap)
 *   - slow items with leftovers at closing (Telur Mata, Sambal Sotong, Mee Goreng, Kuih Lapis, Onde-Onde)
 *   - declining items (Nasi Lemak Rendang, Lemon Tea)
 *   - a peak-hour item (Cendol at 15:00)
 *
 * Run this class's main() to RESET the data folder to the demo data.
 * The app also calls seed() automatically on first run when users.txt is empty.
 */
public class SeedData {

    /** Average portions sold per day for each item, in the same order as the menu below. */
    private static final double[] DEMAND = {
        // S001 Nasi Lemak Kak Ros
        10.5, 6.5, 4.5, 2.5, 2.0, 7.0, 5.5,
        // S002 Mamak Corner
        13.0, 7.5, 6.0, 5.5, 2.5, 12.0, 7.0,
        // S003 Kuih & Drinks
        4.0, 9.5, 3.5, 6.0, 6.0, 5.0, 6.0
    };

    /** 1 = rising, -1 = declining, 0 = steady (same order as DEMAND). */
    private static final int[] TREND = {
        1, 0, -1, 0, 0, 0, 0,
        1, 0, 0, 0, 0, 0, 0,
        0, 1, 0, 0, 0, -1, 0
    };

    /** Utility class. */
    private SeedData() {
    }

    /**
     * Resets the data folder to the demo data and prints the logins.
     */
    public static void main(String[] args) {
        // Always write and read numbers as 3.50, even on computers set to use a decimal comma
        java.util.Locale.setDefault(java.util.Locale.US);
        DataStore store = new DataStore();
        seed(store, LocalDateTime.now());
        store.saveAll();
        printLogins();
        DataStore check = new DataStore();
        check.loadAll();
        System.out.println("\nReloaded from files: " + check.getUserCount() + " users, "
                + check.getStallCount() + " stalls, " + check.getMenuItemCount() + " menu items, "
                + check.getOrderCount() + " orders, " + check.getPromotionCount() + " promotions.");
    }

    /** Prints the demo accounts. */
    public static void printLogins() {
        System.out.println("Demo logins (username / password):");
        System.out.println("  Admin       : admin   / admin123");
        System.out.println("  Stall owner : kakros  / owner123  (Nasi Lemak Kak Ros)");
        System.out.println("  Stall owner : ahmad   / owner123  (Mamak Corner Ahmad)");
        System.out.println("  Stall owner : meiling / owner123  (Kuih & Drinks Mei Ling)");
        System.out.println("  Students    : aiman, siti, weijie, priya, hafiz / pass123");
    }

    /**
     * Adds the demo data to an EMPTY DataStore (does not save).
     *
     * @param now the current time; history is generated for the 14 days before it
     */
    public static void seed(DataStore store, LocalDateTime now) {
        Random rnd = new Random(2026); // fixed seed = same data every time

        // ---------- users ----------
        store.addUser(new Admin("U001", "admin", "admin123", "Puan Faridah Admin"));
        store.addUser(new StallOwner("U002", "kakros", "owner123", "Rosnah binti Ismail", "S001"));
        store.addUser(new StallOwner("U003", "ahmad", "owner123", "Ahmad Kamal bin Yusof", "S002"));
        store.addUser(new StallOwner("U004", "meiling", "owner123", "Tan Mei Ling", "S003"));
        store.addUser(new Student("U005", "aiman", "pass123", "Muhammad Aiman bin Razak", "25001234"));
        store.addUser(new Student("U006", "siti", "pass123", "Siti Nurhaliza binti Omar", "25001567"));
        store.addUser(new Student("U007", "weijie", "pass123", "Lim Wei Jie", "25002089"));
        store.addUser(new Student("U008", "priya", "pass123", "Priya a/p Subramaniam", "25002311"));
        store.addUser(new Student("U009", "hafiz", "pass123", "Hafiz bin Abdullah", "25002745"));

        // ---------- stalls ----------
        store.addStall(new Stall("S001", "Nasi Lemak Kak Ros", "KK12 Cafeteria",
                LocalTime.of(7, 0), LocalTime.of(15, 0), "U002"));
        store.addStall(new Stall("S002", "Mamak Corner Ahmad", "FSKTM Cafe",
                LocalTime.of(8, 0), LocalTime.of(21, 0), "U003"));
        store.addStall(new Stall("S003", "Kuih & Drinks Mei Ling", "Main Library Kiosk",
                LocalTime.of(7, 30), LocalTime.of(18, 0), "U004"));

        // ---------- menu: id, stall, name, category, price, dailyQuota ----------
        addItem(store, "M001", "S001", "Nasi Lemak Biasa", "Rice", 3.50, 12);
        addItem(store, "M002", "S001", "Nasi Lemak Ayam Goreng", "Rice", 8.50, 8);
        addItem(store, "M003", "S001", "Nasi Lemak Rendang", "Rice", 9.00, 8);
        addItem(store, "M004", "S001", "Telur Mata (add-on)", "Side", 1.50, 8);
        addItem(store, "M005", "S001", "Sambal Sotong (add-on)", "Side", 4.00, 6);
        addItem(store, "M006", "S001", "Teh O Ais", "Drink", 2.00, 10);
        addItem(store, "M007", "S001", "Kopi O Panas", "Drink", 2.20, 8);

        addItem(store, "M008", "S002", "Roti Canai", "Bread", 1.50, 15);
        addItem(store, "M009", "S002", "Roti Telur", "Bread", 2.50, 10);
        addItem(store, "M010", "S002", "Maggi Goreng", "Noodle", 6.50, 8);
        addItem(store, "M011", "S002", "Nasi Goreng Kampung", "Rice", 7.50, 8);
        addItem(store, "M012", "S002", "Mee Goreng Mamak", "Noodle", 7.00, 8);
        addItem(store, "M013", "S002", "Teh Tarik", "Drink", 2.50, 15);
        addItem(store, "M014", "S002", "Milo Ais", "Drink", 3.00, 10);

        addItem(store, "M015", "S003", "Kuih Lapis", "Kuih", 1.50, 12);
        addItem(store, "M016", "S003", "Karipap Pusing", "Kuih", 1.80, 12);
        addItem(store, "M017", "S003", "Onde-Onde", "Kuih", 2.00, 10);
        addItem(store, "M018", "S003", "Seri Muka", "Kuih", 2.20, 8);
        addItem(store, "M019", "S003", "Air Bandung", "Drink", 3.00, 8);
        addItem(store, "M020", "S003", "Lemon Tea Ais", "Drink", 2.80, 8);
        addItem(store, "M021", "S003", "Cendol", "Dessert", 4.50, 8);

        // ---------- 1 active promotion: 10% off Teh Tarik today ----------
        LocalDate today = now.toLocalDate();
        Promotion promo = new Promotion("P001", "M013", 10, today.atTime(8, 0), today.atTime(21, 0), false, 0);
        store.addPromotion(promo);

        // ---------- order history ----------
        int orderNo = 1;
        for (int dayOffset = 14; dayOffset >= 0; dayOffset--) {
            LocalDate day = today.minusDays(dayOffset);
            Order[] dayOrders = new Order[200];
            int dayCount = 0;
            for (int s = 0; s < 3; s++) {
                String stallId = "S00" + (s + 1);
                MenuItem[] menu = store.getMenuForStall(stallId);
                int[] remaining = new int[menu.length];
                for (int m = 0; m < menu.length; m++) {
                    int index = s * 7 + m;
                    double factor = 1.0;
                    if (TREND[index] == 1) {
                        factor = dayOffset > 7 ? 0.8 : 1.15;
                    } else if (TREND[index] == -1) {
                        factor = dayOffset > 7 ? 1.4 : 0.55;
                    }
                    double noise = 0.8 + rnd.nextDouble() * 0.4;
                    int sold = (int) Math.round(DEMAND[index] * factor * noise);
                    remaining[m] = Math.min(sold, menu[m].getDailyQuota());
                }
                // turn the portions into orders of 1-3 lines
                while (sum(remaining) > 0 && dayCount < dayOrders.length) {
                    LocalDateTime time = pickTime(rnd, stallId, day);
                    boolean peakCendol = false;
                    if (stallId.equals("S003") && remaining[6] > 0 && rnd.nextInt(10) < 7) {
                        time = day.atTime(15, rnd.nextInt(60)); // Cendol peak at 15:00
                        peakCendol = true;
                    }
                    if (dayOffset == 0 && !time.isBefore(now)) {
                        // today: this sale would be in the future, so skip this portion
                        takeRandom(rnd, remaining);
                        continue;
                    }
                    String studentId = "U00" + (5 + rnd.nextInt(5));
                    Order o = new Order("TEMP", studentId, stallId, OrderStatus.COLLECTED, 0, time, 0);
                    int lines = peakCendol ? 1 : 1 + rnd.nextInt(3);
                    double discount = 0;
                    for (int l = 0; l < lines && sum(remaining) > 0; l++) {
                        int m = peakCendol ? 6 : takeIndex(rnd, remaining);
                        int qty = Math.min(remaining[m], 1 + (rnd.nextInt(4) == 0 ? 1 : 0));
                        if (qty <= 0 || o.getTotalQuantity() + qty > Order.MAX_TOTAL_QTY) {
                            break;
                        }
                        remaining[m] -= qty;
                        OrderItem line = new OrderItem(menu[m].getId(), menu[m].getName(), menu[m].getPrice(), qty);
                        o.addItem(line);
                        if (promo.getMenuItemId().equals(menu[m].getId()) && promo.isActiveAt(time)) {
                            discount += promo.discountFor(line.getSubtotal());
                        }
                        if (dayOffset == 0) {
                            menu[m].setStock(Math.max(0, menu[m].getStock() - qty));
                        }
                    }
                    if (o.getItemCount() == 0) {
                        continue;
                    }
                    o.setDiscount(discount);
                    dayOrders[dayCount++] = o;
                }
            }
            // sort the day's orders by time (insertion sort)
            for (int i = 1; i < dayCount; i++) {
                Order key = dayOrders[i];
                int j = i - 1;
                while (j >= 0 && dayOrders[j].getCreatedAt().isAfter(key.getCreatedAt())) {
                    dayOrders[j + 1] = dayOrders[j];
                    j--;
                }
                dayOrders[j + 1] = key;
            }
            // give final IDs, queue numbers and statuses
            int[] queue = new int[3];
            for (int i = 0; i < dayCount; i++) {
                Order temp = dayOrders[i];
                int stallIndex = temp.getStallId().charAt(3) - '1';
                queue[stallIndex]++;
                OrderStatus status = chooseStatus(rnd);
                Order real = new Order(String.format("O%04d", orderNo++), temp.getStudentId(), temp.getStallId(),
                        status, queue[stallIndex], temp.getCreatedAt(), temp.getDiscount());
                for (int k = 0; k < temp.getItemCount(); k++) {
                    real.addItem(temp.getItem(k));
                }
                if (status == OrderStatus.CANCELLED && dayOffset == 0) {
                    restock(store, real); // a cancelled order gave its stock back
                }
                store.addOrder(real);
            }
        }
        makeLiveOrders(store, today);
    }

    // ---------- helpers ----------

    /** Creates a menu item whose stock starts at the daily quota. */
    private static void addItem(DataStore store, String id, String stallId, String name, String category,
            double price, int quota) {
        store.addMenuItem(new MenuItem(id, stallId, name, category, price, quota, quota, true));
    }

    private static int sum(int[] a) {
        int total = 0;
        for (int i = 0; i < a.length; i++) {
            total += a[i];
        }
        return total;
    }

    /** Picks a random index whose remaining count is above 0 (weighted by count). */
    private static int takeIndex(Random rnd, int[] remaining) {
        int r = rnd.nextInt(sum(remaining));
        for (int i = 0; i < remaining.length; i++) {
            r -= remaining[i];
            if (r < 0) {
                return i;
            }
        }
        return 0;
    }

    private static void takeRandom(Random rnd, int[] remaining) {
        remaining[takeIndex(rnd, remaining)]--;
    }

    /** Picks an order time using each stall's busy hours (lunch rush 12-14). */
    private static LocalDateTime pickTime(Random rnd, String stallId, LocalDate day) {
        int[] hours;
        int[] weights;
        if (stallId.equals("S001")) {
            hours = new int[]{7, 8, 9, 10, 11, 12, 13, 14};
            weights = new int[]{2, 4, 2, 1, 2, 7, 6, 2};
        } else if (stallId.equals("S002")) {
            hours = new int[]{8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20};
            weights = new int[]{3, 2, 2, 2, 6, 6, 2, 1, 1, 2, 3, 3, 2};
        } else {
            hours = new int[]{8, 9, 10, 11, 12, 13, 14, 15, 16, 17};
            weights = new int[]{2, 2, 3, 2, 4, 4, 2, 2, 3, 2};
        }
        int total = 0;
        for (int i = 0; i < weights.length; i++) {
            total += weights[i];
        }
        int r = rnd.nextInt(total);
        int hour = hours[0];
        for (int i = 0; i < weights.length; i++) {
            r -= weights[i];
            if (r < 0) {
                hour = hours[i];
                break;
            }
        }
        return day.atTime(hour, rnd.nextInt(60));
    }

    /** Most orders were collected; about 4% were cancelled. */
    private static OrderStatus chooseStatus(Random rnd) {
        return rnd.nextInt(100) < 4 ? OrderStatus.CANCELLED : OrderStatus.COLLECTED;
    }

    /**
     * Makes the newest few orders of today still "in progress" for each stall,
     * so the demo always has orders to move along: PENDING, PENDING, PREPARING, READY.
     */
    private static void makeLiveOrders(DataStore store, LocalDate today) {
        OrderStatus[] live = {OrderStatus.PENDING, OrderStatus.PENDING, OrderStatus.PREPARING, OrderStatus.READY};
        for (int s = 0; s < store.getStallCount(); s++) {
            Order[] orders = store.getOrdersForStall(store.getStall(s).getId()); // newest first
            int k = 0;
            for (int i = 0; i < orders.length && k < live.length; i++) {
                if (!orders[i].getCreatedAt().toLocalDate().equals(today)) {
                    break;
                }
                if (orders[i].getStatus() != OrderStatus.CANCELLED) {
                    orders[i].setStatus(live[k++]);
                }
            }
        }
    }

    private static void restock(DataStore store, Order o) {
        for (int i = 0; i < o.getItemCount(); i++) {
            MenuItem m = store.findMenuItemById(o.getItem(i).getMenuItemId());
            if (m != null) {
                m.setStock(Math.min(m.getDailyQuota(), m.getStock() + o.getItem(i).getQuantity()));
            }
        }
    }
}
