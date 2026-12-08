package makanq.ai;

import java.time.LocalDate;
import java.time.LocalTime;
import makanq.data.DataStore;
import makanq.model.MenuItem;
import makanq.model.Order;
import makanq.model.OrderItem;
import makanq.model.OrderStatus;
import makanq.model.Stall;

/**
 * Layer 1 of the AI feature: "smart rules" in plain Java.
 * Works fully offline, so the feature always shows something even when the
 * AI model cannot be reached.
 *
 * For each menu item it looks at the last 14 complete days of orders and
 * classifies the item with simple, explainable rules:
 *   SLOW      - sell-through below 50%  -> closing-time discount (SDG 12)
 *   DECLINING - sales down > 25% week on week -> short promo
 *   STAR      - top 20% by portions sold and not falling -> bundle with a slow item
 *   PEAK-HOUR - 40%+ of sales in one hour -> early-bird deal to spread the queue
 */
public class SalesAnalyzer {

    private static final int DAYS = 14;
    private static final int MAX_SUGGESTIONS = 6;

    private final DataStore store;

    public SalesAnalyzer(DataStore store) {
        this.store = store;
    }

    /**
     * Works out ItemStats for every item of a stall, using the 14 full days
     * before 'today' (today itself is not finished yet, so it is skipped).
     */
    public ItemStats[] analyze(String stallId, LocalDate today) {
        MenuItem[] menu = store.getMenuForStall(stallId);
        ItemStats[] stats = new ItemStats[menu.length];
        for (int i = 0; i < menu.length; i++) {
            stats[i] = new ItemStats(menu[i]);
        }
        LocalDate from = today.minusDays(DAYS);       // first day included
        LocalDate weekSplit = today.minusDays(7);     // start of "this week"

        for (int i = 0; i < store.getOrderCount(); i++) {
            Order o = store.getOrder(i);
            LocalDate d = o.getCreatedAt().toLocalDate();
            if (!o.getStallId().equals(stallId) || o.getStatus() == OrderStatus.CANCELLED
                    || d.isBefore(from) || !d.isBefore(today)) {
                continue;
            }
            int hour = o.getCreatedAt().getHour();
            for (int j = 0; j < o.getItemCount(); j++) {
                OrderItem line = o.getItem(j);
                ItemStats s = find(stats, line.getMenuItemId());
                if (s == null) {
                    continue; // item no longer on the menu
                }
                s.qtyTotal += line.getQuantity();
                s.revenue += line.getSubtotal();
                s.qtyByHour[hour] += line.getQuantity();
                if (d.isBefore(weekSplit)) {
                    s.qtyLastWeek += line.getQuantity();
                } else {
                    s.qtyThisWeek += line.getQuantity();
                }
            }
        }
        return stats;
    }

    /**
     * Applies the smart rules and returns promotion suggestions
     * (most important first: SLOW, DECLINING, STAR, PEAK-HOUR).
     */
    public Suggestion[] suggest(String stallId, LocalDate today) {
        Stall stall = store.findStallById(stallId);
        ItemStats[] stats = analyze(stallId, today);
        Suggestion[] result = new Suggestion[MAX_SUGGESTIONS];
        int count = 0;
        if (stall == null || stats.length == 0) {
            return new Suggestion[0];
        }
        boolean[] used = new boolean[stats.length]; // one suggestion per item
        LocalTime open = stall.getOpenTime();
        LocalTime close = stall.getCloseTime();

        // Rule 1: SLOW -> closing-time discount to cut food waste
        for (int i = 0; i < stats.length && count < MAX_SUGGESTIONS; i++) {
            ItemStats s = stats[i];
            if (s.getSellThrough() < 0.5) {
                double leftoverRatio = 1 - s.getSellThrough();
                int pct = roundTo5(10 + leftoverRatio * 25);    // more leftovers -> bigger discount
                pct = Math.max(10, Math.min(30, pct));          // keep between 10% and 30%
                LocalTime start = later(close.minusHours(2), open);
                int saved = (int) Math.round(s.getAvgLeftover() * 0.5); // assume half the leftovers sell
                String reason = String.format("Only %.0f%% sell-through: about %.0f of %d portions are left at "
                        + "closing every day. A closing-time discount turns waste into sales (SDG 12).",
                        s.getSellThrough() * 100, s.getAvgLeftover(), s.getItem().getDailyQuota());
                result[count++] = new Suggestion(s.getItem().getId(), s.getItem().getName(), Suggestion.SLOW,
                        reason, pct, start, close, saved);
                used[i] = true;
            }
        }

        // Rule 2: DECLINING -> short promotion
        for (int i = 0; i < stats.length && count < MAX_SUGGESTIONS; i++) {
            ItemStats s = stats[i];
            if (!used[i] && s.qtyLastWeek >= 5 && s.getTrendPercent() < -25) {
                String reason = String.format("Sales fell %.0f%% this week (%d vs %d portions). "
                        + "A short promo can win students back.",
                        -s.getTrendPercent(), s.qtyThisWeek, s.qtyLastWeek);
                result[count++] = new Suggestion(s.getItem().getId(), s.getItem().getName(),
                        Suggestion.DECLINING, reason, 15, open, close, (int) Math.round(s.getAvgLeftover() * 0.3));
                used[i] = true;
            }
        }

        // Rule 3: STAR -> bundle a slow item with the best seller at its busiest hour
        int starIndex = findStar(stats);
        if (starIndex >= 0 && count < MAX_SUGGESTIONS) {
            ItemStats star = stats[starIndex];
            int target = slowestUnused(stats, used, starIndex);
            if (target >= 0) {
                ItemStats t = stats[target];
                LocalTime start = later(LocalTime.of(star.getBestHour(), 0), open);
                LocalTime end = earlier(start.plusHours(1), close);
                if (end.isAfter(start)) {
                    String reason = String.format("%s is your best seller (%d sold in 14 days, %+.0f%% trend), busiest at "
                            + "%02d:00. Offer %s at 15%% off during that hour as an add-on bundle.",
                            star.getItem().getName(), star.getQtyTotal(), star.getTrendPercent(),
                            star.getBestHour(), t.getItem().getName());
                    result[count++] = new Suggestion(t.getItem().getId(), t.getItem().getName(), Suggestion.STAR,
                            reason, 15, start, end, (int) Math.round(t.getAvgLeftover() * 0.3));
                    used[target] = true;
                }
            }
        }

        // Rule 4: PEAK-HOUR -> early-bird deal before the rush
        for (int i = 0; i < stats.length && count < MAX_SUGGESTIONS; i++) {
            ItemStats s = stats[i];
            if (!used[i] && s.qtyTotal >= 10 && s.getBestHourShare() >= 0.4) {
                LocalTime peak = LocalTime.of(s.getBestHour(), 0);
                LocalTime start = later(peak.minusHours(1), open);
                if (peak.isAfter(start)) {
                    String reason = String.format("%.0f%% of its sales happen at %02d:00, so the queue is long. "
                            + "An early-bird deal spreads students out.", s.getBestHourShare() * 100, s.getBestHour());
                    result[count++] = new Suggestion(s.getItem().getId(), s.getItem().getName(),
                            Suggestion.PEAK_HOUR, reason, 10, start, peak, 0);
                    used[i] = true;
                }
            }
        }

        Suggestion[] exact = new Suggestion[count];
        for (int i = 0; i < count; i++) {
            exact[i] = result[i];
        }
        return exact;
    }

    // ---------- small helpers ----------

    private ItemStats find(ItemStats[] stats, String itemId) {
        for (int i = 0; i < stats.length; i++) {
            if (stats[i].getItem().getId().equals(itemId)) {
                return stats[i];
            }
        }
        return null;
    }

    /**
     * The star is the best seller among the top 20% by portions sold whose
     * sales are not falling. Returns -1 if there is none.
     */
    private int findStar(ItemStats[] stats) {
        int best = -1;
        for (int i = 0; i < stats.length; i++) {
            if (stats[i].qtyTotal > 0 && stats[i].getTrendPercent() >= 0 && isTop20Percent(stats, i)
                    && (best < 0 || stats[i].qtyTotal > stats[best].qtyTotal)) {
                best = i;
            }
        }
        return best;
    }

    /** True if the item's rank by portions sold is inside the top 20% (at least the top 2). */
    private boolean isTop20Percent(ItemStats[] stats, int index) {
        int higher = 0;
        for (int i = 0; i < stats.length; i++) {
            if (stats[i].qtyTotal > stats[index].qtyTotal) {
                higher++;
            }
        }
        int limit = Math.max(2, (int) Math.ceil(stats.length * 0.2));
        return higher < limit;
    }

    /**
     * Lowest sell-through item that has no suggestion yet, is below 80%, and
     * is not a peak-hour item (those get their own early-bird suggestion).
     */
    private int slowestUnused(ItemStats[] stats, boolean[] used, int skip) {
        int best = -1;
        for (int i = 0; i < stats.length; i++) {
            if (i == skip || used[i] || stats[i].getSellThrough() >= 0.8 || stats[i].getBestHourShare() >= 0.4) {
                continue;
            }
            if (best < 0 || stats[i].getSellThrough() < stats[best].getSellThrough()) {
                best = i;
            }
        }
        return best;
    }

    private int roundTo5(double value) {
        return (int) (Math.round(value / 5.0) * 5);
    }

    private LocalTime later(LocalTime a, LocalTime b) {
        return a.isAfter(b) ? a : b;
    }

    private LocalTime earlier(LocalTime a, LocalTime b) {
        return a.isBefore(b) ? a : b;
    }
}
