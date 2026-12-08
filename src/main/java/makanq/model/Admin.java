package makanq.model;

/**
 * Campus administrator: manages stalls and stall-owner accounts and views
 * the campus-wide sales summary. Subclass of User with no extra fields.
 */
public class Admin extends User {

    public Admin(String id, String username, String password, String fullName) {
        super(id, username, password, fullName);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    public String[] getMenuOptions() {
        return new String[]{
            "1. Manage stalls",
            "2. Manage stall owners",
            "3. Campus sales summary",
            "0. Logout"
        };
    }

    @Override
    public String getWelcomeMessage() {
        return "Admin panel - logged in as " + getFullName() + ".";
    }

    @Override
    protected String extraFileFields() {
        return "";
    }
}
