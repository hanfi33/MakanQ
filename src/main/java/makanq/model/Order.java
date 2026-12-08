package makanq.model;

import java.time.LocalDateTime;

/**
 * A student's order from one stall.
 * The order lines are kept in a plain array (OrderItem[]) with a separate
 * counter (itemCount) - no ArrayList.
 * File format (orders.txt):
 * id|studentId|stallId|status|queueNo|createdAt|discount|itemId:name:price:qty;itemId:name:price:qty
 */
public class Order {

    /** Business rule 4: max 10 items (total quantity) per order. */
    public static final int MAX_TOTAL_QTY = 10;

    private String id;
    private String studentId;
    private String stallId;
    private OrderStatus status;
    private int queueNo;
    private LocalDateTime createdAt;
    private double discount;

    // plain array + counter instead of ArrayList
    private OrderItem[] items = new OrderItem[MAX_TOTAL_QTY];
    private int itemCount = 0;

    public Order(String id, String studentId, String stallId, OrderStatus status,
            int queueNo, LocalDateTime createdAt, double discount) {
        this.id = Validate.text(id, "Order ID");
        this.studentId = Validate.text(studentId, "Student ID");
        this.stallId = Validate.text(stallId, "Stall ID");
        this.status = status;
        this.queueNo = queueNo;
        this.createdAt = createdAt.withSecond(0).withNano(0);
        setDiscount(discount);
    }

    /**
     * Adds a line to the order. If the same item is already in the order,
     * its quantity is increased instead of adding a second line.
     */
    public void addItem(OrderItem newItem) {
        if (getTotalQuantity() + newItem.getQuantity() > MAX_TOTAL_QTY) {
            throw new IllegalArgumentException("An order can have at most " + MAX_TOTAL_QTY + " items.");
        }
        for (int i = 0; i < itemCount; i++) {
            if (items[i].getMenuItemId().equals(newItem.getMenuItemId())) {
                items[i].setQuantity(items[i].getQuantity() + newItem.getQuantity());
                return;
            }
        }
        items[itemCount] = newItem;
        itemCount++;
    }

    /** @return total number of portions in this order */
    public int getTotalQuantity() {
        int total = 0;
        for (int i = 0; i < itemCount; i++) {
            total += items[i].getQuantity();
        }
        return total;
    }

    /** @return sum of price x qty before discount */
    public double getSubtotal() {
        double sum = 0;
        for (int i = 0; i < itemCount; i++) {
            sum += items[i].getSubtotal();
        }
        return Validate.money(sum);
    }

    /** Business rule 7: total = sum(price x qty) minus promotion discount. */
    public double getTotal() {
        return Validate.money(getSubtotal() - discount);
    }

    /** @return a short one-line list of items, e.g. "2x Nasi Lemak, 1x Teh Tarik" */
    public String getItemsSummary() {
        String text = "";
        for (int i = 0; i < itemCount; i++) {
            if (i > 0) {
                text += ", ";
            }
            text += items[i].getQuantity() + "x " + items[i].getItemName();
        }
        return text;
    }

    public String toFileString() {
        String itemText = "";
        for (int i = 0; i < itemCount; i++) {
            if (i > 0) {
                itemText += ";";
            }
            itemText += items[i].toFileString();
        }
        return id + "|" + studentId + "|" + stallId + "|" + status + "|" + queueNo + "|"
                + createdAt + "|" + String.format("%.2f", discount) + "|" + itemText;
    }

    public static Order fromFileString(String line) {
        String[] p = line.split("\\|");
        if (p.length < 8) {
            throw new IllegalArgumentException("Not enough fields for an order.");
        }
        Order o = new Order(p[0], p[1], p[2], OrderStatus.valueOf(p[3]), Integer.parseInt(p[4]),
                LocalDateTime.parse(p[5]), Double.parseDouble(p[6]));
        String[] parts = p[7].split(";");
        for (int i = 0; i < parts.length; i++) {
            o.addItem(OrderItem.fromFileString(parts[i]));
        }
        return o;
    }

    @Override
    public String toString() {
        return String.format("%-6s Q%-3d %-10s RM%6.2f  %s", id, queueNo, status, getTotal(), getItemsSummary());
    }

    // ---------- getters and setters ----------

    public String getId() {
        return id;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getStallId() {
        return stallId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public int getQueueNo() {
        return queueNo;
    }

    public void setQueueNo(int queueNo) {
        this.queueNo = queueNo;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public double getDiscount() {
        return discount;
    }

    public void setDiscount(double discount) {
        if (discount < 0) {
            throw new IllegalArgumentException("Discount cannot be negative.");
        }
        this.discount = Validate.money(discount);
    }

    public int getItemCount() {
        return itemCount;
    }

    /** @return the order line at position index (0 to itemCount-1) */
    public OrderItem getItem(int index) {
        return items[index];
    }
}
