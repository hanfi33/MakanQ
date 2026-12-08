package makanq.exception;

/**
 * Thrown when an order breaks a rule: empty order, quantity below 1, more than 10 items, or an illegal status change (rules 1, 2, 4).
 */
public class InvalidOrderException extends MakanQException {

    public InvalidOrderException(String message) {
        super(message);
    }
}
