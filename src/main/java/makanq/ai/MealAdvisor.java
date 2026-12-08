package makanq.ai;

import makanq.data.DataStore;
import makanq.exception.AIServiceException;
import makanq.model.MenuItem;
import makanq.model.Promotion;
import makanq.model.Stall;
import makanq.model.Student;
import makanq.service.AppClock;
import makanq.service.PromotionService;

/**
 * Student-side AI feature: "What should I eat?"
 * The student gives a budget and a craving; the AI picks a meal from the
 * stalls that are open right now. If the AI is unavailable, a simple rule
 * (best-value items under budget, promotions first) is used instead.
 */
public class MealAdvisor {

    private final DataStore store;
    private final AIHelper ai;
    private final PromotionService promotions;
    private final AppClock clock;

    public MealAdvisor(DataStore store, AIHelper ai, PromotionService promotions, AppClock clock) {
        this.store = store;
        this.ai = ai;
        this.promotions = promotions;
        this.clock = clock;
    }

    /**
     * @param budget  maximum RM the student wants to spend (must be > 0)
     * @param craving free text like "something spicy" (may be empty)
     */
    public AdviceResult recommend(Student student, double budget, String craving) {
        String menuText = buildOpenMenuText();
        if (menuText.isEmpty()) {
            return new AdviceResult("No stalls are open right now, so there is nothing to recommend.",
                    false, "", new Suggestion[0]);
        }
        String prompt = "A student has RM" + String.format("%.2f", budget) + " to spend"
                + (craving == null || craving.trim().isEmpty() ? "" : " and feels like: " + craving.trim())
                + ".\nThese stalls are open now (price after any promotion):\n" + menuText
                + "\nRecommend one meal (food + drink if the budget allows) within the budget, from ONE stall. "
                + "Give the item names, stall, total price in RM, and one short reason. Under 60 words. "
                + "Plain text.";
        try {
            String reply = ai.ask(prompt);
            AILogger.log(student.getUsername(), "Meal recommendation", ai.getModel(), reply);
            return new AdviceResult(reply, true, "", new Suggestion[0]);
        } catch (AIServiceException e) {
            return new AdviceResult(ruleBasedPick(budget), false,
                    "AI service unavailable (" + e.getMessage() + ") - showing a simple best-value pick instead.",
                    new Suggestion[0]);
        }
    }

    /** Lists items of open stalls, one per line, for the prompt. */
    private String buildOpenMenuText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < store.getStallCount(); i++) {
            Stall s = store.getStall(i);
            if (!s.isOpenAt(clock.now().toLocalTime())) {
                continue;
            }
            MenuItem[] menu = store.getMenuForStall(s.getId());
            for (int j = 0; j < menu.length; j++) {
                if (menu[j].isAvailable() && menu[j].getStock() > 0) {
                    sb.append("- ").append(s.getName()).append(": ").append(menu[j].getName())
                            .append(" (").append(menu[j].getCategory()).append(") RM")
                            .append(String.format("%.2f", priceNow(menu[j]))).append("\n");
                }
            }
        }
        return sb.toString();
    }

    /** Fallback: up to 3 cheapest-first items within budget, promotions marked. */
    private String ruleBasedPick(double budget) {
        MenuItem[] picks = new MenuItem[3];
        String[] stallNames = new String[3];
        int count = 0;
        // simple selection: repeat 3 times, each time take the cheapest unpicked item under budget
        for (int round = 0; round < 3; round++) {
            MenuItem best = null;
            String bestStall = "";
            for (int i = 0; i < store.getStallCount(); i++) {
                Stall s = store.getStall(i);
                if (!s.isOpenAt(clock.now().toLocalTime())) {
                    continue;
                }
                MenuItem[] menu = store.getMenuForStall(s.getId());
                for (int j = 0; j < menu.length; j++) {
                    MenuItem m = menu[j];
                    if (!m.isAvailable() || m.getStock() == 0 || priceNow(m) > budget || alreadyPicked(picks, count, m)) {
                        continue;
                    }
                    if (best == null || priceNow(m) < priceNow(best)) {
                        best = m;
                        bestStall = s.getName();
                    }
                }
            }
            if (best == null) {
                break;
            }
            picks[count] = best;
            stallNames[count] = bestStall;
            count++;
        }
        if (count == 0) {
            return "Sorry, nothing on the open menus fits RM" + String.format("%.2f", budget) + ".";
        }
        StringBuilder sb = new StringBuilder("Best-value options within RM" + String.format("%.2f", budget) + ":\n");
        for (int i = 0; i < count; i++) {
            Promotion p = promotions.getActivePromotionFor(picks[i].getId());
            sb.append("- ").append(picks[i].getName()).append(" at ").append(stallNames[i])
                    .append(String.format(" - RM%.2f", priceNow(picks[i])))
                    .append(p != null ? "  (" + p.getPercentOff() + "% off now!)" : "").append("\n");
        }
        return sb.toString();
    }

    private boolean alreadyPicked(MenuItem[] picks, int count, MenuItem m) {
        for (int i = 0; i < count; i++) {
            if (picks[i] == m) {
                return true;
            }
        }
        return false;
    }

    /** @return the item's price after any active promotion */
    private double priceNow(MenuItem m) {
        Promotion p = promotions.getActivePromotionFor(m.getId());
        double price = m.getPrice();
        return p == null ? price : Math.round((price - p.discountFor(price)) * 100.0) / 100.0;
    }
}
