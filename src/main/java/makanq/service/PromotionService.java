package makanq.service;

import java.time.LocalDateTime;
import makanq.data.DataStore;
import makanq.exception.InvalidInputException;
import makanq.exception.UnauthorizedActionException;
import makanq.model.MenuItem;
import makanq.model.Promotion;
import makanq.model.StallOwner;

/**
 * Creates and looks up promotions.
 * Business rule 8: discount 1-50%, and only one active promotion per item
 * (two promotions for the same item may not overlap in time).
 */
public class PromotionService {

    private final DataStore store;
    private final AppClock clock;

    public PromotionService(DataStore store, AppClock clock) {
        this.store = store;
        this.clock = clock;
    }

    /**
     * Creates a promotion for an item in the owner's stall.
     *
     * @param fromAI        true if it came from an AI suggestion
     * @param portionsSaved estimated portions of food saved (0 if unknown)
     */
    public Promotion createPromotion(StallOwner owner, String itemId, int percentOff,
            LocalDateTime start, LocalDateTime end, boolean fromAI, int portionsSaved)
            throws InvalidInputException, UnauthorizedActionException {
        MenuItem item = store.findMenuItemById(itemId == null ? "" : itemId);
        if (item == null) {
            throw new InvalidInputException("No menu item with ID " + itemId + ".");
        }
        if (owner == null || !item.getStallId().equals(owner.getStallId())) {
            throw new UnauthorizedActionException("You can only create promotions for your own stall.");
        }
        if (percentOff < 1 || percentOff > 50) {
            throw new InvalidInputException("Discount must be between 1% and 50%.");
        }
        if (start == null || end == null || !end.isAfter(start)) {
            throw new InvalidInputException("Promotion end time must be after the start time.");
        }
        if (!end.isAfter(clock.now())) {
            throw new InvalidInputException("Promotion would already be over. Choose a later end time.");
        }
        // rule 8: no overlapping promotion for the same item
        for (int i = 0; i < store.getPromotionCount(); i++) {
            Promotion p = store.getPromotion(i);
            if (p.getMenuItemId().equals(item.getId())
                    && start.isBefore(p.getEnd()) && p.getStart().isBefore(end)) {
                throw new InvalidInputException(item.getName() + " already has a promotion (" + p.getId()
                        + ") during that time. Only one active promotion per item.");
            }
        }
        Promotion promo = new Promotion(store.nextPromotionId(), item.getId(), percentOff, start, end,
                fromAI, portionsSaved);
        store.addPromotion(promo);
        store.savePromotions();
        return promo;
    }

    /** Deletes one of the owner's promotions. */
    public void removePromotion(StallOwner owner, String promoId)
            throws InvalidInputException, UnauthorizedActionException {
        Promotion p = store.findPromotionById(promoId == null ? "" : promoId);
        if (p == null) {
            throw new InvalidInputException("No promotion with ID " + promoId + ".");
        }
        MenuItem item = store.findMenuItemById(p.getMenuItemId());
        if (item != null && !item.getStallId().equals(owner.getStallId())) {
            throw new UnauthorizedActionException("You can only remove your own stall's promotions.");
        }
        store.removePromotion(p.getId());
        store.savePromotions();
    }

    /** @return the promotion active for an item at a given time, or null */
    public Promotion getActivePromotionFor(String itemId, LocalDateTime time) {
        for (int i = 0; i < store.getPromotionCount(); i++) {
            Promotion p = store.getPromotion(i);
            if (p.getMenuItemId().equals(itemId) && p.isActiveAt(time)) {
                return p;
            }
        }
        return null;
    }

    /** @return the promotion active right now for an item, or null */
    public Promotion getActivePromotionFor(String itemId) {
        return getActivePromotionFor(itemId, clock.now());
    }

    /** @return all promotions (past, active and future) of one stall */
    public Promotion[] listForStall(String stallId) {
        int n = 0;
        for (int i = 0; i < store.getPromotionCount(); i++) {
            if (belongsToStall(store.getPromotion(i), stallId)) {
                n++;
            }
        }
        Promotion[] result = new Promotion[n];
        int k = 0;
        for (int i = 0; i < store.getPromotionCount(); i++) {
            if (belongsToStall(store.getPromotion(i), stallId)) {
                result[k++] = store.getPromotion(i);
            }
        }
        return result;
    }

    /** @return total estimated portions saved by promotions created from AI suggestions */
    public int totalPortionsSavedFromAI() {
        int total = 0;
        for (int i = 0; i < store.getPromotionCount(); i++) {
            if (store.getPromotion(i).isFromAI()) {
                total += store.getPromotion(i).getPortionsSaved();
            }
        }
        return total;
    }

    /** @return number of promotions created from AI suggestions */
    public int countFromAI() {
        int n = 0;
        for (int i = 0; i < store.getPromotionCount(); i++) {
            if (store.getPromotion(i).isFromAI()) {
                n++;
            }
        }
        return n;
    }

    /** @return text status: ACTIVE, UPCOMING or ENDED */
    public String statusOf(Promotion p) {
        LocalDateTime now = clock.now();
        if (p.isActiveAt(now)) {
            return "ACTIVE";
        }
        return now.isBefore(p.getStart()) ? "UPCOMING" : "ENDED";
    }

    private boolean belongsToStall(Promotion p, String stallId) {
        MenuItem item = store.findMenuItemById(p.getMenuItemId());
        return item != null && item.getStallId().equals(stallId);
    }
}
