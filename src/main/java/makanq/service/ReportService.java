package makanq.service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import makanq.data.DataStore;
import makanq.model.Order;
import makanq.model.OrderItem;
import makanq.model.OrderStatus;
import makanq.model.Stall;

/**
 * Sales reports for stall owners and the admin.
 * Cancelled orders are never counted as sales.
 * Reports can be saved as .txt files in the "reports" folder.
 */
public class ReportService {

    private final DataStore store;
    private final PromotionService promotions;
    private final AppClock clock;

    public ReportService(DataStore store, PromotionService promotions, AppClock clock) {
        this.store = store;
        this.promotions = promotions;
        this.clock = clock;
    }

    /** @return true if the order counts as a sale (not cancelled) */
    private boolean isSale(Order o) {
        return o.getStatus() != OrderStatus.CANCELLED;
    }

    /** @return true if the order date is between from and to (inclusive) */
    private boolean inRange(Order o, LocalDate from, LocalDate to) {
        LocalDate d = o.getCreatedAt().toLocalDate();
        return !d.isBefore(from) && !d.isAfter(to);
    }

    /** @return total money taken by a stall on one day (after discounts) */
    public double dailySales(String stallId, LocalDate date) {
        double total = 0;
        for (int i = 0; i < store.getOrderCount(); i++) {
            Order o = store.getOrder(i);
            if (o.getStallId().equals(stallId) && isSale(o) && o.getCreatedAt().toLocalDate().equals(date)) {
                total += o.getTotal();
            }
        }
        return Math.round(total * 100.0) / 100.0;
    }

    /** @return daily totals from 'from' to 'to', one array element per day */
    public double[] dailySeries(String stallId, LocalDate from, LocalDate to) {
        int days = (int) (to.toEpochDay() - from.toEpochDay()) + 1;
        double[] series = new double[Math.max(days, 0)];
        for (int d = 0; d < series.length; d++) {
            series[d] = dailySales(stallId, from.plusDays(d));
        }
        return series;
    }

    /** @return number of non-cancelled orders of a stall in a date range */
    public int orderCount(String stallId, LocalDate from, LocalDate to) {
        int n = 0;
        for (int i = 0; i < store.getOrderCount(); i++) {
            Order o = store.getOrder(i);
            if (o.getStallId().equals(stallId) && isSale(o) && inRange(o, from, to)) {
                n++;
            }
        }
        return n;
    }

    /**
     * Groups all order lines of a stall by item, sorted by revenue (highest first).
     * Uses a plain ItemSales[] array + counter instead of a HashMap.
     */
    public ItemSales[] salesByItem(String stallId, LocalDate from, LocalDate to) {
        ItemSales[] rows = new ItemSales[50];
        int count = 0;
        for (int i = 0; i < store.getOrderCount(); i++) {
            Order o = store.getOrder(i);
            if (!o.getStallId().equals(stallId) || !isSale(o) || !inRange(o, from, to)) {
                continue;
            }
            for (int j = 0; j < o.getItemCount(); j++) {
                OrderItem line = o.getItem(j);
                // find the row for this item (linear search)
                int index = -1;
                for (int k = 0; k < count; k++) {
                    if (rows[k].getItemId().equals(line.getMenuItemId())) {
                        index = k;
                        break;
                    }
                }
                if (index == -1) {
                    if (count == rows.length) { // grow the array
                        ItemSales[] bigger = new ItemSales[rows.length * 2];
                        for (int k = 0; k < count; k++) {
                            bigger[k] = rows[k];
                        }
                        rows = bigger;
                    }
                    rows[count] = new ItemSales(line.getMenuItemId(), line.getItemName());
                    index = count;
                    count++;
                }
                rows[index].add(line.getQuantity(), line.getSubtotal());
            }
        }
        // copy to exact size, then bubble sort by revenue (descending)
        ItemSales[] result = new ItemSales[count];
        for (int i = 0; i < count; i++) {
            result[i] = rows[i];
        }
        for (int i = 0; i < result.length - 1; i++) {
            for (int j = 0; j < result.length - 1 - i; j++) {
                if (result[j].getRevenue() < result[j + 1].getRevenue()) {
                    ItemSales temp = result[j];
                    result[j] = result[j + 1];
                    result[j + 1] = temp;
                }
            }
        }
        return result;
    }

    /** @return the n best-selling items (by revenue) over the last 14 days */
    public ItemSales[] topItems(String stallId, int n) {
        LocalDate today = clock.today();
        ItemSales[] all = salesByItem(stallId, today.minusDays(13), today);
        int size = Math.min(n, all.length);
        ItemSales[] top = new ItemSales[size];
        for (int i = 0; i < size; i++) {
            top[i] = all[i];
        }
        return top;
    }

    /**
     * Builds a text sales report for one stall, with a # bar chart.
     */
    public String buildStallReport(String stallId, LocalDate from, LocalDate to) {
        Stall stall = store.findStallById(stallId);
        String name = stall == null ? stallId : stall.getName();
        ItemSales[] rows = salesByItem(stallId, from, to);
        double grandTotal = 0;
        double maxRevenue = 0;
        for (int i = 0; i < rows.length; i++) {
            maxRevenue = Math.max(maxRevenue, rows[i].getRevenue());
        }
        double[] series = dailySeries(stallId, from, to);
        for (int i = 0; i < series.length; i++) {
            grandTotal += series[i];
        }

        StringBuilder sb = new StringBuilder();
        sb.append("MakanQ Sales Report - ").append(name).append("\n");
        sb.append("Period: ").append(from).append(" to ").append(to).append("\n");
        sb.append("Generated: ").append(clock.now().toString().replace('T', ' ')).append("\n");
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%-24s %5s %10s  %s%n", "Item", "Qty", "Revenue", "Chart"));
        for (int i = 0; i < rows.length; i++) {
            int bars = maxRevenue == 0 ? 0 : (int) Math.round(rows[i].getRevenue() / maxRevenue * 20);
            sb.append(String.format("%-24s %5d %10.2f  %s%n", shorten(rows[i].getItemName(), 24),
                    rows[i].getQuantity(), rows[i].getRevenue(), "#".repeat(bars)));
        }
        if (rows.length == 0) {
            sb.append("No sales in this period.\n");
        }
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("Orders: %d   Net sales after discounts: RM %.2f%n",
                orderCount(stallId, from, to), grandTotal));
        return sb.toString();
    }

    /**
     * Builds the campus-wide summary for the admin.
     */
    public String campusSummary() {
        LocalDate today = clock.today();
        LocalDate weekStart = today.minusDays(6);
        StringBuilder sb = new StringBuilder();
        sb.append("MakanQ Campus Sales Summary\n");
        sb.append("Generated: ").append(clock.now().toString().replace('T', ' ')).append("\n");
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%-28s %10s %12s %8s%n", "Stall", "Today RM", "Last 7d RM", "Orders"));
        double totalToday = 0;
        double totalWeek = 0;
        int totalOrders = 0;
        for (int i = 0; i < store.getStallCount(); i++) {
            Stall s = store.getStall(i);
            double t = dailySales(s.getId(), today);
            double w = 0;
            double[] series = dailySeries(s.getId(), weekStart, today);
            for (int d = 0; d < series.length; d++) {
                w += series[d];
            }
            int n = orderCount(s.getId(), weekStart, today);
            totalToday += t;
            totalWeek += w;
            totalOrders += n;
            sb.append(String.format("%-28s %10.2f %12.2f %8d%n", shorten(s.getName(), 28), t, w, n));
        }
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%-28s %10.2f %12.2f %8d%n", "TOTAL", totalToday, totalWeek, totalOrders));
        sb.append("\nSDG 12 impact (promotions created from AI suggestions):\n");
        sb.append("  AI-based promotions created : ").append(promotions.countFromAI()).append("\n");
        sb.append("  Estimated portions saved    : ").append(promotions.totalPortionsSavedFromAI()).append("\n");
        return sb.toString();
    }

    /**
     * Saves a report to reports/<name>_<timestamp>.txt.
     *
     * @return the path of the saved file
     * @throws IOException if the file cannot be written
     */
    public String saveReport(String baseName, String content) throws IOException {
        File dir = new File("reports");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        File file = new File(dir, baseName + "_" + stamp + ".txt");
        try (PrintWriter out = new PrintWriter(new FileWriter(file))) {
            out.print(content);
        }
        return file.getPath();
    }

    private String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + ".";
    }
}
