package makanq.service;

import makanq.data.DataStore;
import makanq.exception.InvalidInputException;
import makanq.exception.UnauthorizedActionException;
import makanq.model.MenuItem;
import makanq.model.StallOwner;

/**
 * Menu management for stall owners.
 * Business rule 10: only the owner of a stall can change its menu.
 */
public class MenuService {

    private final DataStore store;

    public MenuService(DataStore store) {
        this.store = store;
    }

    /** @return all menu items of a stall (array sized exactly) */
    public MenuItem[] listMenu(String stallId) {
        return store.getMenuForStall(stallId);
    }

    /**
     * Adds a new item to the owner's stall. Today's stock starts at the daily quota.
     */
    public MenuItem addItem(StallOwner owner, String name, String category, double price, int dailyQuota)
            throws InvalidInputException, UnauthorizedActionException {
        checkHasStall(owner);
        try {
            MenuItem item = new MenuItem(store.nextMenuItemId(), owner.getStallId(), name, category,
                    price, dailyQuota, dailyQuota, true);
            store.addMenuItem(item);
            store.saveMenu();
            return item;
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException(e.getMessage());
        }
    }

    /**
     * Changes an item's details. All values are validated before anything changes.
     */
    public void updateItem(StallOwner owner, String itemId, String name, String category,
            double price, int dailyQuota, boolean available)
            throws InvalidInputException, UnauthorizedActionException {
        MenuItem item = getOwnedItem(owner, itemId);
        // build a temporary copy first so a bad value does not half-update the item
        try {
            new MenuItem(item.getId(), item.getStallId(), name, category, price, item.getStock(), dailyQuota, available);
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException(e.getMessage());
        }
        item.setName(name);
        item.setCategory(category);
        item.setPrice(price);
        item.setDailyQuota(dailyQuota);
        item.setAvailable(available);
        store.saveMenu();
    }

    /** Removes an item from the menu. Past orders keep their copy of name and price. */
    public void removeItem(StallOwner owner, String itemId)
            throws InvalidInputException, UnauthorizedActionException {
        MenuItem item = getOwnedItem(owner, itemId);
        store.removeMenuItem(item.getId());
        store.saveMenu();
    }

    /** Sets today's remaining stock for one item. */
    public void setStock(StallOwner owner, String itemId, int stock)
            throws InvalidInputException, UnauthorizedActionException {
        MenuItem item = getOwnedItem(owner, itemId);
        if (stock < 0 || stock > 9999) {
            throw new InvalidInputException("Stock must be between 0 and 9999.");
        }
        item.setStock(stock);
        store.saveMenu();
    }

    /** Start of a new day: every item's stock goes back to its daily quota. */
    public int restockAll(StallOwner owner) throws UnauthorizedActionException {
        checkHasStall(owner);
        MenuItem[] menu = store.getMenuForStall(owner.getStallId());
        for (int i = 0; i < menu.length; i++) {
            menu[i].setStock(menu[i].getDailyQuota());
        }
        store.saveMenu();
        return menu.length;
    }

    // ---------- helpers ----------

    /**
     * Finds an item and checks that it belongs to the owner's stall.
     */
    private MenuItem getOwnedItem(StallOwner owner, String itemId)
            throws InvalidInputException, UnauthorizedActionException {
        checkHasStall(owner);
        if (itemId == null || itemId.trim().isEmpty()) {
            throw new InvalidInputException("Please choose a menu item.");
        }
        MenuItem item = store.findMenuItemById(itemId);
        if (item == null) {
            throw new InvalidInputException("No menu item with ID " + itemId + ".");
        }
        if (!item.getStallId().equals(owner.getStallId())) {
            throw new UnauthorizedActionException("You can only edit items from your own stall.");
        }
        return item;
    }

    private void checkHasStall(StallOwner owner) throws UnauthorizedActionException {
        if (owner == null || store.findStallById(owner.getStallId()) == null) {
            throw new UnauthorizedActionException("Your account is not linked to a stall. Ask the admin.");
        }
    }
}
