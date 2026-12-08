package makanq.model;

/**
 * The owner of one food stall. Manages the stall's menu, orders and promotions.
 * Subclass of User: adds the stall ID and overrides the role methods.
 */
public class StallOwner extends User {

    private String stallId;

    public StallOwner(String id, String username, String password, String fullName, String stallId) {
        super(id, username, password, fullName);
        setStallId(stallId);
    }

    @Override
    public String getRole() {
        return "OWNER";
    }

    @Override
    public String[] getMenuOptions() {
        return new String[]{
            "1. Manage menu",
            "2. View orders",
            "3. Update order status",
            "4. Sales report",
            "5. AI promotion suggestions",
            "6. Manage promotions",
            "0. Logout"
        };
    }

    @Override
    public String getWelcomeMessage() {
        return "Welcome back, " + getFullName() + ". Let's check today's orders.";
    }

    @Override
    protected String extraFileFields() {
        return "|" + stallId;
    }

    public String getStallId() {
        return stallId;
    }

    /** "-" means the owner has no stall assigned yet. */
    public void setStallId(String stallId) {
        this.stallId = Validate.text(stallId, "Stall ID");
    }
}
