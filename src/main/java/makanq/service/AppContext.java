package makanq.service;

import makanq.ai.AIHelper;
import makanq.ai.MealAdvisor;
import makanq.ai.PromotionAdvisor;
import makanq.data.Config;
import makanq.data.DataStore;
import makanq.data.SeedData;

/**
 * Builds the DataStore and every service ONCE, so the console menu and the
 * Swing GUI share exactly the same objects and business rules.
 */
public class AppContext {

    private final Config config;
    private final AppClock clock;
    private final DataStore store;
    private final AuthService auth;
    private final MenuService menu;
    private final PromotionService promotions;
    private final OrderService orders;
    private final ReportService reports;
    private final AdminService admin;
    private final AIHelper ai;
    private final PromotionAdvisor promotionAdvisor;
    private final MealAdvisor mealAdvisor;

    /**
     * Loads config.txt and the data files. On the very first run (no users
     * yet) the demo data is created automatically.
     */
    public AppContext() {
        config = new Config();
        clock = new AppClock(config);
        store = new DataStore();
        store.loadAll();
        if (store.getUserCount() == 0) {
            System.out.println("First run: creating demo data in the data folder...");
            SeedData.seed(store, clock.now());
            store.saveAll();
            SeedData.printLogins();
        } else if (store.getOrderCount() > 0) {
            // the AI looks at the last 14 days, so very old demo data gives empty results
            java.time.LocalDate newest = store.getOrder(store.getOrderCount() - 1).getCreatedAt().toLocalDate();
            if (newest.isBefore(clock.today().minusDays(7))) {
                System.out.println("[NOTE] The newest order is from " + newest + ". Run makanq.data.SeedData "
                        + "to refresh the demo data to today's dates (this resets the data folder).");
            }
        }
        auth = new AuthService(store);
        menu = new MenuService(store);
        promotions = new PromotionService(store, clock);
        orders = new OrderService(store, promotions, clock);
        reports = new ReportService(store, promotions, clock);
        admin = new AdminService(store);
        ai = new AIHelper(config);
        promotionAdvisor = new PromotionAdvisor(store, ai, promotions, clock);
        mealAdvisor = new MealAdvisor(store, ai, promotions, clock);
    }

    public Config getConfig() {
        return config;
    }

    public AppClock getClock() {
        return clock;
    }

    public DataStore getStore() {
        return store;
    }

    public AuthService getAuth() {
        return auth;
    }

    public MenuService getMenu() {
        return menu;
    }

    public PromotionService getPromotions() {
        return promotions;
    }

    public OrderService getOrders() {
        return orders;
    }

    public ReportService getReports() {
        return reports;
    }

    public AdminService getAdmin() {
        return admin;
    }

    public AIHelper getAi() {
        return ai;
    }

    public PromotionAdvisor getPromotionAdvisor() {
        return promotionAdvisor;
    }

    public MealAdvisor getMealAdvisor() {
        return mealAdvisor;
    }
}
