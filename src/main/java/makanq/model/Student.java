package makanq.model;

/**
 * A student who browses stalls, places orders and tracks them.
 * Subclass of User: adds a matric number and overrides the role methods.
 */
public class Student extends User {

    private String matricNo;

    public Student(String id, String username, String password, String fullName, String matricNo) {
        super(id, username, password, fullName);
        setMatricNo(matricNo);
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }

    @Override
    public String[] getMenuOptions() {
        return new String[]{
            "1. Browse stalls and menus",
            "2. Place order",
            "3. My orders",
            "4. Cancel order",
            "5. Ask MakanQ AI what to eat",
            "0. Logout"
        };
    }

    @Override
    public String getWelcomeMessage() {
        return "Hi " + getFullName() + "! Hungry? Pre-order and skip the queue.";
    }

    @Override
    protected String extraFileFields() {
        return "|" + matricNo;
    }

    public String getMatricNo() {
        return matricNo;
    }

    public void setMatricNo(String matricNo) {
        this.matricNo = Validate.text(matricNo, "Matric number");
    }
}
