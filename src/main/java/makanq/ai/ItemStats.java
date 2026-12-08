package makanq.ai;

import makanq.model.MenuItem;

/**
 * Sales numbers for one menu item over the last 14 days, worked out by
 * SalesAnalyzer. These numbers drive the smart rules and are also sent to
 * the AI model as context.
 */
public class ItemStats {

    private final MenuItem item;
    int qtyTotal;          // portions sold in 14 days
    int qtyThisWeek;       // last 7 days
    int qtyLastWeek;       // the 7 days before that
    double revenue;        // RM in 14 days
    int[] qtyByHour = new int[24];

    ItemStats(MenuItem item) {
        this.item = item;
    }

    public MenuItem getItem() {
        return item;
    }

    public int getQtyTotal() {
        return qtyTotal;
    }

    public double getRevenue() {
        return Math.round(revenue * 100.0) / 100.0;
    }

    /** @return average portions sold per day */
    public double getAvgDaily() {
        return qtyTotal / 14.0;
    }

    /** @return % change this week vs last week (0 if no sales last week) */
    public double getTrendPercent() {
        if (qtyLastWeek == 0) {
            return qtyThisWeek > 0 ? 100 : 0;
        }
        return (qtyThisWeek - qtyLastWeek) * 100.0 / qtyLastWeek;
    }

    /**
     * Sell-through = sold / prepared. Below 50% means a lot is left over
     * at closing (food waste).
     */
    public double getSellThrough() {
        return Math.min(1.0, getAvgDaily() / item.getDailyQuota());
    }

    /** @return portions left over on an average day */
    public double getAvgLeftover() {
        return Math.max(0, item.getDailyQuota() - getAvgDaily());
    }

    /** @return the hour (0-23) with the most portions sold */
    public int getBestHour() {
        int best = 0;
        for (int h = 1; h < 24; h++) {
            if (qtyByHour[h] > qtyByHour[best]) {
                best = h;
            }
        }
        return best;
    }

    /** @return share (0-1) of sales that happen in the best hour */
    public double getBestHourShare() {
        return qtyTotal == 0 ? 0 : (double) qtyByHour[getBestHour()] / qtyTotal;
    }

    /** One line summary used in the AI prompt and the console. */
    public String toSummaryLine() {
        return String.format("%s: RM%.2f, sold %d in 14 days (%.1f/day of %d prepared, sell-through %.0f%%), "
                + "trend %+.0f%% week-on-week, busiest hour %02d:00 (%.0f%% of sales)",
                item.getName(), item.getPrice(), qtyTotal, getAvgDaily(), item.getDailyQuota(),
                getSellThrough() * 100, getTrendPercent(), getBestHour(), getBestHourShare() * 100);
    }
}
