package makanq.exception;

/**
 * Thrown when user-entered data is invalid (bad price, bad time, record not found, duplicate promotion, etc.).
 */
public class InvalidInputException extends MakanQException {

    public InvalidInputException(String message) {
        super(message);
    }
}
