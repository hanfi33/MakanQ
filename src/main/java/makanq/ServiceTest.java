package makanq;

import java.io.File;
import java.time.LocalDateTime;
import java.time.LocalTime;
import makanq.data.DataStore;
import makanq.data.SeedData;
import makanq.model.MenuItem;
import makanq.model.Order;
import makanq.model.OrderStatus;
import makanq.model.StallOwner;
import makanq.model.Student;
import makanq.service.AdminService;
import makanq.service.AppClock;
import makanq.service.AuthService;
import makanq.service.MenuService;
import makanq.service.OrderService;
import makanq.service.PromotionService;

/**
 * Plain-Java tests (no JUnit) for business rules 1-10.
 * Each rule has a passing case and a failing case; the result is printed as
 * PASS or FAIL. Uses a separate "test_data" folder so real data is untouched.
 */
public class ServiceTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        // fresh demo data in a separate folder, clock fixed at 12:30
        deleteFolder(new File("test_data"));
        DataStore store = new DataStore("test_data");
        SeedData.seed(store, LocalDateTime.now().withHour(12).withMinute(30));
        store.saveAll();

        AppClock lunch = new AppClock(LocalTime.of(12, 30));
        PromotionService promos = new PromotionService(store, lunch);
        OrderService orders = new OrderService(store, promos, lunch);
        AuthService auth = new AuthService(store);
        MenuService menu = new MenuService(store);
        AdminService admin = new AdminService(store);

        Student aiman = (Student) store.findUserByUsername("aiman");
        Student siti = (Student) store.findUserByUsername("siti");
        StallOwner kakros = (StallOwner) store.findUserByUsername("kakros");
        StallOwner ahmad = (StallOwner) store.findUserByUsername("ahmad");
        MenuItem kopi = store.findMenuItemById("M007"); // S001, Kopi O Panas
        kopi.setStock(5);

        System.out.println("=== MakanQ business rule tests ===");

        // Rule 1: status flow
        Order o1 = orders.placeOrder(aiman, "S001", new String[]{"M007"}, new int[]{1});
        check("R1 pass: PENDING -> PREPARING", ok(() -> orders.updateStatus(kakros, o1.getId(), OrderStatus.PREPARING)));
        check("R1 fail: PREPARING -> COLLECTED (skips READY)",
                fails(() -> orders.updateStatus(kakros, o1.getId(), OrderStatus.COLLECTED), "InvalidOrderException"));

        // Rule 2: only own order, only while PENDING
        Order o2 = orders.placeOrder(aiman, "S001", new String[]{"M007"}, new int[]{1});
        check("R2 fail: another student cancels", fails(() -> orders.cancelOrder(siti, o2.getId()), "UnauthorizedActionException"));
        check("R2 pass: owner of order cancels PENDING", ok(() -> orders.cancelOrder(aiman, o2.getId())));
        check("R2 fail: cancel a PREPARING order", fails(() -> orders.cancelOrder(aiman, o1.getId()), "InvalidOrderException"));

        // Rule 3: stock reduces / restores / blocks
        int before = kopi.getStock();
        Order o3 = orders.placeOrder(aiman, "S001", new String[]{"M007"}, new int[]{2});
        check("R3 pass: stock reduced by 2", kopi.getStock() == before - 2);
        orders.cancelOrder(aiman, o3.getId());
        check("R3 pass: stock restored after cancel", kopi.getStock() == before);
        check("R3 fail: order more than stock",
                fails(() -> orders.placeOrder(aiman, "S001", new String[]{"M007"}, new int[]{kopi.getStock() + 1}),
                        "OutOfStockException"));

        // Rule 4: quantity 1..10
        store.findMenuItemById("M001").setStock(50);
        check("R4 pass: exactly 10 items", ok(() -> orders.placeOrder(aiman, "S001", new String[]{"M001"}, new int[]{10})));
        check("R4 fail: 11 items", fails(() -> orders.placeOrder(aiman, "S001", new String[]{"M001"}, new int[]{11}),
                "InvalidOrderException"));
        check("R4 fail: quantity 0", fails(() -> orders.placeOrder(aiman, "S001", new String[]{"M001"}, new int[]{0}),
                "InvalidOrderException"));

        // Rule 5: stall must be open (S001 closes 15:00)
        OrderService night = new OrderService(store, promos, new AppClock(LocalTime.of(22, 0)));
        check("R5 pass: order at 12:30", ok(() -> orders.placeOrder(siti, "S001", new String[]{"M001"}, new int[]{1})));
        check("R5 fail: order at 22:00", fails(() -> night.placeOrder(siti, "S001", new String[]{"M001"}, new int[]{1}),
                "StallClosedException"));

        // Rule 6: queue number per stall per day
        Order a = orders.placeOrder(siti, "S001", new String[]{"M001"}, new int[]{1});
        Order b = orders.placeOrder(siti, "S001", new String[]{"M001"}, new int[]{1});
        check("R6 pass: queue numbers go up by 1", b.getQueueNo() == a.getQueueNo() + 1);

        // Rule 7: total = sum - promotion (seed has 10% off Teh Tarik M013 today)
        Order t = orders.placeOrder(siti, "S002", new String[]{"M013", "M008"}, new int[]{2, 1});
        check("R7 pass: total = 2x2.50 + 1.50 - 10% of 5.00 = 6.00", Math.abs(t.getTotal() - 6.00) < 0.001);
        check("R7 pass: discount is 0.50", Math.abs(t.getDiscount() - 0.50) < 0.001);

        // Rule 8: 1-50% and one active promotion per item
        LocalDateTime now = lunch.now();
        check("R8 pass: 20% promo on Kopi", ok(() -> promos.createPromotion(kakros, "M007", 20, now, now.plusHours(1), false, 0)));
        check("R8 fail: overlapping promo on Kopi",
                fails(() -> promos.createPromotion(kakros, "M007", 10, now.plusMinutes(30), now.plusHours(2), false, 0),
                        "InvalidInputException"));
        check("R8 fail: 60% discount",
                fails(() -> promos.createPromotion(kakros, "M006", 60, now, now.plusHours(1), false, 0), "InvalidInputException"));

        // Rule 9: unique username, password >= 6
        check("R9 pass: register new student", ok(() -> auth.registerStudent("newbie", "secret1", "New Student", "25009999")));
        check("R9 fail: duplicate username", fails(() -> auth.registerStudent("aiman", "secret1", "Copy Cat", "25008888"),
                "AuthenticationException"));
        check("R9 fail: short password", fails(() -> auth.registerStudent("shorty", "abc", "Short Pw", "25007777"),
                "AuthenticationException"));
        check("R9 pass: login works", ok(() -> auth.login("aiman", "pass123")));
        check("R9 fail: wrong password", fails(() -> auth.login("aiman", "wrong!!"), "AuthenticationException"));

        // Rule 10: only the stall owner edits menu / orders
        check("R10 pass: owner edits own item", ok(() -> menu.setStock(kakros, "M001", 20)));
        check("R10 fail: other owner edits item", fails(() -> menu.setStock(ahmad, "M001", 0), "UnauthorizedActionException"));
        Order o4 = orders.placeOrder(aiman, "S001", new String[]{"M001"}, new int[]{1});
        check("R10 fail: other owner updates order",
                fails(() -> orders.updateStatus(ahmad, o4.getId(), OrderStatus.PREPARING), "UnauthorizedActionException"));

        // Extra: input validation and admin rules
        check("Extra fail: negative price", fails(() -> menu.addItem(kakros, "Bad", "Rice", -1, 5), "InvalidInputException"));
        check("Extra fail: bad time text", fails(() -> admin.addStall("X", "Y", "25:99", "10:00"), "InvalidInputException"));
        check("Extra fail: stall already has owner",
                fails(() -> admin.addOwner("owner2", "owner123", "Second Owner", "S001"), "InvalidInputException"));

        // Extra: files reload correctly after a "restart"
        DataStore reloaded = new DataStore("test_data");
        reloaded.loadAll();
        check("Files: same order count after reload", reloaded.getOrderCount() == store.getOrderCount());
        check("Files: stock saved", reloaded.findMenuItemById("M001").getStock() == store.findMenuItemById("M001").getStock());
        check("Files: new user saved", reloaded.findUserByUsername("newbie") != null);

        System.out.println("----------------------------------");
        System.out.println("PASSED: " + passed + "   FAILED: " + failed);
        deleteFolder(new File("test_data"));
    }

    // ---------- tiny test helpers ----------

    /** A piece of code that may throw (used with lambdas). */
    interface Action {
        void run() throws Exception;
    }

    /** @return true if the action runs without any exception */
    private static boolean ok(Action action) {
        try {
            action.run();
            return true;
        } catch (Exception e) {
            System.out.println("      unexpected: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            return false;
        }
    }

    /** @return true if the action throws the expected exception type */
    private static boolean fails(Action action, String expectedType) {
        try {
            action.run();
            System.out.println("      expected " + expectedType + " but nothing was thrown");
            return false;
        } catch (Exception e) {
            boolean match = e.getClass().getSimpleName().equals(expectedType);
            System.out.println("      -> " + e.getClass().getSimpleName() + ": " + e.getMessage());
            return match;
        }
    }

    private static void check(String name, boolean result) {
        System.out.println((result ? "PASS  " : "FAIL  ") + name);
        if (result) {
            passed++;
        } else {
            failed++;
        }
    }

    private static void deleteFolder(File dir) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (int i = 0; i < files.length; i++) {
                files[i].delete();
            }
        }
        dir.delete();
    }
}
