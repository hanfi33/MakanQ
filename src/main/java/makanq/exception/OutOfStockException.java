package makanq.exception;

/**
 * Thrown when an order asks for more portions than the stall has in stock (business rule 3).
 */
public class OutOfStockException extends MakanQException {

    public OutOfStockException(String message) {
        super(message);
    }
}
