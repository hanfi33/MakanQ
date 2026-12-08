package makanq.model;

/**
 * One dish or drink sold by a stall.
 * stock      = portions left today
 * dailyQuota = portions the stall prepares each day (used by the AI analysis
 *              to estimate leftovers / food waste)
 * File format (menu.txt): id|stallId|name|category|price|stock|dailyQuota|available
 */
public class MenuItem {

    private String id;
    private String stallId;
    private String name;
    private String category;
    private double price;
    private int stock;
    private int dailyQuota;
    private boolean available;

    public MenuItem(String id, String stallId, String name, String category,
            double price, int stock, int dailyQuota, boolean available) {
        setId(id);
        setStallId(stallId);
        setName(name);
        setCategory(category);
        setPrice(price);
        setStock(stock);
        setDailyQuota(dailyQuota);
        setAvailable(available);
    }

    public String toFileString() {
        return id + "|" + stallId + "|" + name + "|" + category + "|"
                + String.format("%.2f", price) + "|" + stock + "|" + dailyQuota + "|" + available;
    }

    public static MenuItem fromFileString(String line) {
        String[] p = line.split("\\|");
        if (p.length < 8) {
            throw new IllegalArgumentException("Not enough fields for a menu item.");
        }
        return new MenuItem(p[0], p[1], p[2], p[3], Double.parseDouble(p[4]),
                Integer.parseInt(p[5]), Integer.parseInt(p[6]), Boolean.parseBoolean(p[7]));
    }

    @Override
    public String toString() {
        return String.format("%-5s %-26s %-8s RM%6.2f  stock %3d", id, name, category, price, stock);
    }

    // ---------- getters and setters ----------

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = Validate.text(id, "Item ID");
    }

    public String getStallId() {
        return stallId;
    }

    public void setStallId(String stallId) {
        this.stallId = Validate.text(stallId, "Stall ID");
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Validate.text(name, "Item name");
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = Validate.text(category, "Category");
    }

    public double getPrice() {
        return price;
    }

    /** Price must be more than RM0 and is kept to 2 decimal places. */
    public void setPrice(double price) {
        if (price <= 0 || price > 1000) {
            throw new IllegalArgumentException("Price must be between RM0.01 and RM1000.");
        }
        this.price = Validate.money(price);
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
        this.stock = stock;
    }

    public int getDailyQuota() {
        return dailyQuota;
    }

    public void setDailyQuota(int dailyQuota) {
        if (dailyQuota < 1) {
            throw new IllegalArgumentException("Daily quota must be at least 1.");
        }
        this.dailyQuota = dailyQuota;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
