package makanq.model;

/**
 * Abstract parent class of every account in MakanQ.
 *
 * Inheritance: Student, StallOwner and Admin extend this class.
 * Polymorphism: each subclass overrides getRole(), getMenuOptions(),
 * getWelcomeMessage() and extraFileFields(), so the console and GUI can
 * treat every user the same way and still get role-specific behaviour.
 * Encapsulation: all fields are private and changed only through setters
 * that validate the new value.
 */
public abstract class User {

    private String id;
    private String username;
    private String password;
    private String fullName;

    /**
     * Creates a user. Every value is checked by its setter.
     */
    public User(String id, String username, String password, String fullName) {
        setId(id);
        setUsername(username);
        setPassword(password);
        setFullName(fullName);
    }

    // ---------- abstract methods (each subclass must override) ----------

    /** @return the role keyword, also used as the first field in users.txt */
    public abstract String getRole();

    /** @return the menu lines this role sees in the console menu */
    public abstract String[] getMenuOptions();

    /** @return a short greeting shown after login */
    public abstract String getWelcomeMessage();

    /**
     * Extra fields that only a subclass has (e.g. matric number).
     * Returned already starting with "|" or as an empty string.
     */
    protected abstract String extraFileFields();

    // ---------- normal methods ----------

    /**
     * Compares a typed password with the stored one.
     */
    public boolean checkPassword(String attempt) {
        return attempt != null && attempt.equals(password);
    }

    /**
     * Converts this user to one line of users.txt.
     * Format: ROLE|id|username|password|fullName[|extra]
     */
    public String toFileString() {
        return getRole() + "|" + id + "|" + username + "|" + password + "|" + fullName + extraFileFields();
    }

    /**
     * Rebuilds the correct subclass from one line of users.txt.
     * The first field (role) decides which subclass is created.
     */
    public static User fromFileString(String line) {
        String[] p = line.split("\\|");
        if (p.length < 5) {
            throw new IllegalArgumentException("Not enough fields for a user.");
        }
        String role = p[0];
        if (role.equals("STUDENT")) {
            return new Student(p[1], p[2], p[3], p[4], p.length > 5 ? p[5] : "-");
        } else if (role.equals("OWNER")) {
            return new StallOwner(p[1], p[2], p[3], p[4], p.length > 5 ? p[5] : "-");
        } else if (role.equals("ADMIN")) {
            return new Admin(p[1], p[2], p[3], p[4]);
        }
        throw new IllegalArgumentException("Unknown role: " + role);
    }

    @Override
    public String toString() {
        return String.format("%-6s %-8s %-12s %s", id, getRole(), username, fullName);
    }

    // ---------- getters and setters ----------

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = Validate.text(id, "User ID");
    }

    public String getUsername() {
        return username;
    }

    /** Usernames: 3-20 characters, letters, digits or underscore only. */
    public void setUsername(String username) {
        String u = Validate.text(username, "Username").toLowerCase();
        if (u.length() < 3 || u.length() > 20) {
            throw new IllegalArgumentException("Username must be 3 to 20 characters.");
        }
        for (int i = 0; i < u.length(); i++) {
            char c = u.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '_') {
                throw new IllegalArgumentException("Username can only use letters, digits and _.");
            }
        }
        this.username = u;
    }

    /** Business rule 9: password must be at least 6 characters. */
    public void setPassword(String password) {
        String p = Validate.text(password, "Password");
        if (p.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        this.password = p;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = Validate.text(fullName, "Full name");
    }
}
