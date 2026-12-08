package makanq.exception;

/**
 * Thrown when login fails (wrong username or password) or registration is refused (e.g. username taken).
 */
public class AuthenticationException extends MakanQException {

    public AuthenticationException(String message) {
        super(message);
    }
}
