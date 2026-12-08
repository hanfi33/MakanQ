package makanq.exception;

/**
 * Thrown when a user tries to change data they do not own, e.g. an owner editing another stall's menu (rules 2, 10).
 */
public class UnauthorizedActionException extends MakanQException {

    public UnauthorizedActionException(String message) {
        super(message);
    }
}
