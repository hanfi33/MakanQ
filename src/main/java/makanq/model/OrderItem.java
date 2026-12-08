package makanq.model;

/**
 * One line inside an order: which item, its price at order time, and quantity.
 * The name and price are copied so old orders stay correct even if the menu
 * changes later.
 * Stored inside the order line as: menuItemId:itemName:unitPrice:quantity
 */
public class OrderItem {

    private String menuItemId;
    private String itemName;
    private double unitPrice;
    private int quantity;

    public OrderItem(String menuItemId, String itemName, double unitPrice, int quantity) {
        this.menuItemId = Validate.text(menuItemId, "Item ID");
        this.itemName = Validate.text(itemName, "Item name");
        if (unitPrice <= 0) {
            throw new IllegalArgumentException("Unit price must be more than 0.");
        }
        this.unitPrice = Validate.money(unitPrice);
        setQuantity(quantity);
    }

    /** @return unit price x quantity */
    public double getSubtotal() {
        return Validate.money(unitPrice * quantity);
    }

    public String toFileString() {
        return menuItemId + ":" + itemName + ":" + String.format("%.2f", unitPrice) + ":" + quantity;
    }

    public static OrderItem fromFileString(String text) {
        String[] p = text.split(":");
        if (p.length < 4) {
            throw new IllegalArgumentException("Bad order item: " + text);
        }
        return new OrderItem(p[0], p[1], Double.parseDouble(p[2]), Integer.parseInt(p[3]));
    }

    @Override
    public String toString() {
        return String.format("%2d x %-24s RM%6.2f", quantity, itemName, getSubtotal());
    }

    public String getMenuItemId() {
        return menuItemId;
    }

    public String getItemName() {
        return itemName;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    /** Business rule 4: quantity must be 1 or more. */
    public void setQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be 1 or more.");
        }
        this.quantity = quantity;
    }
}
