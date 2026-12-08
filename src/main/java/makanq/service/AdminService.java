package makanq.service;

import java.time.LocalTime;
import makanq.data.DataStore;
import makanq.exception.InvalidInputException;
import makanq.model.MenuItem;
import makanq.model.Stall;
import makanq.model.StallOwner;
import makanq.model.User;

/**
 * Admin tasks: add/remove stalls and stall-owner accounts.
 */
public class AdminService {

    private final DataStore store;

    public AdminService(DataStore store) {
        this.store = store;
    }

    /**
     * Adds a new stall (with no owner yet).
     *
     * @param openText  opening time like "07:00"
     * @param closeText closing time like "15:00"
     */
    public Stall addStall(String name, String location, String openText, String closeText)
            throws InvalidInputException {
        LocalTime open = parseTime(openText, "Opening time");
        LocalTime close = parseTime(closeText, "Closing time");
        try {
            Stall s = new Stall(store.nextStallId(), name, location, open, close, "-");
            store.addStall(s);
            store.saveStalls();
            return s;
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException(e.getMessage());
        }
    }

    /** Changes a stall's opening hours. */
    public void updateStallHours(String stallId, String openText, String closeText) throws InvalidInputException {
        Stall s = getStall(stallId);
        try {
            s.setHours(parseTime(openText, "Opening time"), parseTime(closeText, "Closing time"));
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException(e.getMessage());
        }
        store.saveStalls();
    }

    /**
     * Removes a stall and its menu items. Past orders stay for the reports.
     * The stall's owner account is kept but unlinked.
     */
    public void removeStall(String stallId) throws InvalidInputException {
        Stall s = getStall(stallId);
        MenuItem[] menu = store.getMenuForStall(s.getId());
        for (int i = 0; i < menu.length; i++) {
            store.removeMenuItem(menu[i].getId());
        }
        StallOwner owner = store.findOwnerOfStall(s.getId());
        if (owner != null) {
            owner.setStallId("-");
        }
        store.removeStall(s.getId());
        store.saveAll();
    }

    /**
     * Creates a stall-owner account linked to a stall that has no owner yet.
     */
    public StallOwner addOwner(String username, String password, String fullName, String stallId)
            throws InvalidInputException {
        Stall s = getStall(stallId);
        if (store.findOwnerOfStall(s.getId()) != null) {
            throw new InvalidInputException(s.getName() + " already has an owner.");
        }
        if (username != null && store.findUserByUsername(username) != null) {
            throw new InvalidInputException("Username '" + username.trim() + "' is already taken.");
        }
        try {
            StallOwner owner = new StallOwner(store.nextUserId(), username, password, fullName, s.getId());
            store.addUser(owner);
            s.setOwnerId(owner.getId());
            store.saveUsers();
            store.saveStalls();
            return owner;
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException(e.getMessage());
        }
    }

    /** Removes a stall-owner account; the stall is left without an owner. */
    public void removeOwner(String userId) throws InvalidInputException {
        User u = store.findUserById(userId == null ? "" : userId.trim().toUpperCase());
        if (!(u instanceof StallOwner)) {
            throw new InvalidInputException("No stall owner with ID " + userId + ".");
        }
        Stall s = store.findStallById(((StallOwner) u).getStallId());
        if (s != null) {
            s.setOwnerId("-");
        }
        store.removeUser(u.getId());
        store.saveUsers();
        store.saveStalls();
    }

    /** @return every stall-owner account (array sized exactly) */
    public StallOwner[] listOwners() {
        int n = 0;
        for (int i = 0; i < store.getUserCount(); i++) {
            if (store.getUser(i) instanceof StallOwner) {
                n++;
            }
        }
        StallOwner[] result = new StallOwner[n];
        int k = 0;
        for (int i = 0; i < store.getUserCount(); i++) {
            if (store.getUser(i) instanceof StallOwner) {
                result[k++] = (StallOwner) store.getUser(i);
            }
        }
        return result;
    }

    /** @return every stall (array sized exactly) */
    public Stall[] listStalls() {
        Stall[] result = new Stall[store.getStallCount()];
        for (int i = 0; i < result.length; i++) {
            result[i] = store.getStall(i);
        }
        return result;
    }

    private Stall getStall(String stallId) throws InvalidInputException {
        Stall s = store.findStallById(stallId == null ? "" : stallId);
        if (s == null) {
            throw new InvalidInputException("No stall with ID " + stallId + ".");
        }
        return s;
    }

    /** Turns "7:30" or "07:30" into a LocalTime, with a friendly error. */
    public static LocalTime parseTime(String text, String fieldName) throws InvalidInputException {
        try {
            String t = text.trim();
            if (t.length() == 4 && t.charAt(1) == ':') {
                t = "0" + t; // allow 7:30
            }
            return LocalTime.parse(t);
        } catch (RuntimeException e) {
            throw new InvalidInputException(fieldName + " must look like 07:30 (24-hour clock).");
        }
    }
}
