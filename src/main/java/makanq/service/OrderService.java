package makanq.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import makanq.data.DataStore;
import makanq.exception.InvalidInputException;
import makanq.exception.InvalidOrderException;
import makanq.exception.OutOfStockException;
import makanq.exception.StallClosedException;
import makanq.exception.UnauthorizedActionException;
import makanq.model.MenuItem;
import makanq.model.Order;
import makanq.model.OrderItem;
import makanq.model.OrderStatus;
import makanq.model.Promotion;
import makanq.model.Stall;
import makanq.model.StallOwner;
import makanq.model.Student;

/**
 * Placing, cancelling and progressing orders. Enforces business rules
 * 1 (status flow), 2 (own + PENDING cancel), 3 (stock), 4 (quantity),
 * 5 (stall open), 6 (queue number), 7 (total with promotion) and 10 (owner only).
 */
public class OrderService {

    private final DataStore store;
    private final PromotionService promotions;
    private final AppClock clock;

    public OrderService(DataStore store, PromotionService promotions, AppClock clock) {
        this.store = store;
        this.promotions = promotions;
        this.clock = clock;
    }

    /**
     * Builds and checks an order WITHOUT saving it, so the UI can show a
     * receipt preview (subtotal, discount, total) before the student confirms.
     *
     * @param itemIds menu item IDs (parallel array with qtys)
     * @param qtys    quantity for each item
     */
    public Order previewOrder(Student student, String stallId, String[] itemIds, int[] qtys)
            throws InvalidInputException, InvalidOrderException, OutOfStockException, StallClosedException {
        return buildOrder(student, stallId, itemIds, qtys);
    }

    /**
     * Places an order: checks every rule, reduces stock, gives a queue number
     * and saves orders.txt and menu.txt.
     */
    public Order placeOrder(Student student, String stallId, String[] itemIds, int[] qtys)
            throws InvalidInputException, InvalidOrderException, OutOfStockException, StallClosedException {
        Order order = buildOrder(student, stallId, itemIds, qtys);

        // all checks passed -> now change the data (rule 3: reduce stock)
        for (int i = 0; i < order.getItemCount(); i++) {
            OrderItem line = order.getItem(i);
            MenuItem item = store.findMenuItemById(line.getMenuItemId());
            item.setStock(item.getStock() - line.getQuantity());
        }
        order.setQueueNo(nextQueueNo(stallId, order.getCreatedAt().toLocalDate()));
        store.addOrder(order);
        store.saveOrders();
        store.saveMenu();
        return order;
    }

    /**
     * Shared checking logic for preview and place.
     */
    private Order buildOrder(Student student, String stallId, String[] itemIds, int[] qtys)
            throws InvalidInputException, InvalidOrderException, OutOfStockException, StallClosedException {
        if (student == null) {
            throw new InvalidOrderException("Only students can place orders.");
        }
        Stall stall = store.findStallById(stallId == null ? "" : stallId);
        if (stall == null) {
            throw new InvalidInputException("Please choose a valid stall.");
        }
        LocalDateTime now = clock.now();
        // rule 5
        if (!stall.isOpenAt(now.toLocalTime())) {
            throw new StallClosedException(stall.getName() + " is closed now. Opening hours: "
                    + stall.getHoursText() + ".");
        }
        // rule 4
        if (itemIds == null || qtys == null || itemIds.length == 0 || itemIds.length != qtys.length) {
            throw new InvalidOrderException("Your cart is empty. Add at least one item.");
        }
        int totalQty = 0;
        for (int i = 0; i < qtys.length; i++) {
            if (qtys[i] < 1) {
                throw new InvalidOrderException("Quantity must be 1 or more.");
            }
            totalQty += qtys[i];
        }
        if (totalQty > Order.MAX_TOTAL_QTY) {
            throw new InvalidOrderException("Max " + Order.MAX_TOTAL_QTY + " items per order (you have "
                    + totalQty + ").");
        }

        Order order = new Order(store.nextOrderId(), student.getId(), stall.getId(), OrderStatus.PENDING,
                0, now, 0);
        double discount = 0;
        for (int i = 0; i < itemIds.length; i++) {
            MenuItem item = store.findMenuItemById(itemIds[i] == null ? "" : itemIds[i]);
            if (item == null || !item.getStallId().equals(stall.getId())) {
                throw new InvalidInputException("Item " + itemIds[i] + " is not on this stall's menu.");
            }
            if (!item.isAvailable()) {
                throw new InvalidOrderException(item.getName() + " is not available right now.");
            }
            // rule 3: count the same item across the whole cart before comparing with stock
            int wanted = 0;
            for (int j = 0; j < itemIds.length; j++) {
                if (item.getId().equalsIgnoreCase(itemIds[j])) {
                    wanted += qtys[j];
                }
            }
            if (wanted > item.getStock()) {
                throw new OutOfStockException("Only " + item.getStock() + " left of " + item.getName()
                        + " (you asked for " + wanted + ").");
            }
            OrderItem line = new OrderItem(item.getId(), item.getName(), item.getPrice(), qtys[i]);
            order.addItem(line);
            // rule 7: promotion discount on this line
            Promotion promo = promotions.getActivePromotionFor(item.getId(), now);
            if (promo != null) {
                discount += promo.discountFor(line.getSubtotal());
            }
        }
        order.setDiscount(discount);
        return order;
    }

    /**
     * Rule 6: queue number per stall per day, starting at 1.
     */
    private int nextQueueNo(String stallId, LocalDate day) {
        int max = 0;
        for (int i = 0; i < store.getOrderCount(); i++) {
            Order o = store.getOrder(i);
            if (o.getStallId().equals(stallId) && o.getCreatedAt().toLocalDate().equals(day)) {
                max = Math.max(max, o.getQueueNo());
            }
        }
        return max + 1;
    }

    /**
     * Rule 2: a student can cancel only their own order and only while PENDING.
     * Rule 3: cancelling restores the stock.
     */
    public void cancelOrder(Student student, String orderId)
            throws InvalidInputException, InvalidOrderException, UnauthorizedActionException {
        Order order = findOrder(orderId);
        if (!order.getStudentId().equals(student.getId())) {
            throw new UnauthorizedActionException("You can only cancel your own orders.");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderException("Order " + order.getId() + " is " + order.getStatus()
                    + " - only PENDING orders can be cancelled.");
        }
        cancelAndRestock(order);
    }

    /**
     * Rule 1 + 10: the stall owner moves an order along the status flow.
     * The owner may also reject (CANCELLED) a PENDING order, which restores stock.
     */
    public void updateStatus(StallOwner owner, String orderId, OrderStatus newStatus)
            throws InvalidInputException, InvalidOrderException, UnauthorizedActionException {
        Order order = findOrder(orderId);
        if (owner == null || !order.getStallId().equals(owner.getStallId())) {
            throw new UnauthorizedActionException("You can only update orders of your own stall.");
        }
        if (newStatus == null || !order.getStatus().canMoveTo(newStatus)) {
            throw new InvalidOrderException("Cannot change order " + order.getId() + " from "
                    + order.getStatus() + " to " + newStatus + ".");
        }
        if (newStatus == OrderStatus.CANCELLED) {
            cancelAndRestock(order);
        } else {
            order.setStatus(newStatus);
            store.saveOrders();
        }
    }

    /** Moves an order to the next status in the normal flow. */
    public OrderStatus advanceStatus(StallOwner owner, String orderId)
            throws InvalidInputException, InvalidOrderException, UnauthorizedActionException {
        Order order = findOrder(orderId);
        OrderStatus next = order.getStatus().nextInFlow();
        if (next == null) {
            throw new InvalidOrderException("Order " + order.getId() + " is already " + order.getStatus() + ".");
        }
        updateStatus(owner, orderId, next);
        return next;
    }

    private void cancelAndRestock(Order order) {
        for (int i = 0; i < order.getItemCount(); i++) {
            OrderItem line = order.getItem(i);
            MenuItem item = store.findMenuItemById(line.getMenuItemId());
            if (item != null) { // item may have been removed from the menu since
                item.setStock(item.getStock() + line.getQuantity());
            }
        }
        order.setStatus(OrderStatus.CANCELLED);
        store.saveOrders();
        store.saveMenu();
    }

    private Order findOrder(String orderId) throws InvalidInputException {
        Order order = store.findOrderById(orderId == null ? "" : orderId);
        if (order == null) {
            throw new InvalidInputException("No order with ID " + orderId + ".");
        }
        return order;
    }

    // ---------- queries ----------

    public Order[] getOrdersForStudent(Student student) {
        return store.getOrdersForStudent(student.getId());
    }

    /**
     * @param statusFilter only orders with this status, or null for all
     */
    public Order[] getOrdersForStall(String stallId, OrderStatus statusFilter) {
        Order[] all = store.getOrdersForStall(stallId);
        if (statusFilter == null) {
            return all;
        }
        int n = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i].getStatus() == statusFilter) {
                n++;
            }
        }
        Order[] result = new Order[n];
        int k = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i].getStatus() == statusFilter) {
                result[k++] = all[i];
            }
        }
        return result;
    }

    /** @return orders of one stall that are still active (PENDING/PREPARING/READY) */
    public Order[] getActiveOrdersForStall(String stallId) {
        Order[] all = store.getOrdersForStall(stallId);
        int n = 0;
        for (int i = 0; i < all.length; i++) {
            if (isActive(all[i])) {
                n++;
            }
        }
        Order[] result = new Order[n];
        int k = 0;
        for (int i = 0; i < all.length; i++) {
            if (isActive(all[i])) {
                result[k++] = all[i];
            }
        }
        return result;
    }

    private boolean isActive(Order o) {
        return o.getStatus() == OrderStatus.PENDING || o.getStatus() == OrderStatus.PREPARING
                || o.getStatus() == OrderStatus.READY;
    }
}
