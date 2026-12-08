package makanq.service;

/**
 * One row of a sales report: how many portions of an item were sold and
 * how much money they brought in (before promotion discounts).
 */
public class ItemSales {

    private final String itemId;
    private final String itemName;
    private int quantity;
    private double revenue;

    public ItemSales(String itemId, String itemName) {
        this.itemId = itemId;
        this.itemName = itemName;
    }

    /** Adds one order line to this row. */
    public void add(int qty, double amount) {
        quantity += qty;
        revenue += amount;
    }

    public String getItemId() {
        return itemId;
    }

    public String getItemName() {
        return itemName;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getRevenue() {
        return Math.round(revenue * 100.0) / 100.0;
    }
}
