package makanq.service;

import makanq.data.DataStore;
import makanq.exception.AuthenticationException;
import makanq.model.Student;
import makanq.model.User;

/**
 * Login and student registration.
 * Business rule 9: usernames are unique and passwords have 6+ characters.
 */
public class AuthService {

    private final DataStore store;

    public AuthService(DataStore store) {
        this.store = store;
    }

    /**
     * Checks a username and password.
     *
     * @return the logged-in user (Student, StallOwner or Admin)
     * @throws AuthenticationException if the details are wrong
     */
    public User login(String username, String password) throws AuthenticationException {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new AuthenticationException("Please enter both username and password.");
        }
        User user = store.findUserByUsername(username);
        if (user == null || !user.checkPassword(password)) {
            // same message for both cases, so attackers can't guess usernames
            throw new AuthenticationException("Wrong username or password.");
        }
        return user;
    }

    /**
     * Creates a new student account and saves users.txt.
     *
     * @throws AuthenticationException if the username is taken or a field is invalid
     */
    public Student registerStudent(String username, String password, String fullName, String matricNo)
            throws AuthenticationException {
        if (username != null && store.findUserByUsername(username) != null) {
            throw new AuthenticationException("Username '" + username.trim() + "' is already taken.");
        }
        if (password == null || password.length() < 6) {
            throw new AuthenticationException("Password must be at least 6 characters.");
        }
        if (matricNo == null || !matricNo.trim().matches("[0-9A-Za-z]{5,12}")) {
            throw new AuthenticationException("Matric number must be 5-12 letters or digits.");
        }
        try {
            Student s = new Student(store.nextUserId(), username, password, fullName, matricNo);
            store.addUser(s);
            store.saveUsers();
            return s;
        } catch (IllegalArgumentException e) {
            // a model setter rejected a value - turn it into our own exception
            throw new AuthenticationException(e.getMessage());
        }
    }
}
