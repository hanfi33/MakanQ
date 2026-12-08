package makanq.exception;

/**
 * Thrown when a student tries to order from a stall outside its opening hours (business rule 5).
 */
public class StallClosedException extends MakanQException {

    public StallClosedException(String message) {
        super(message);
    }
}
