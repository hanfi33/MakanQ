package makanq.model;

/**
 * The life cycle of an order.
 * Business rule 1: PENDING -> PREPARING -> READY -> COLLECTED,
 * and CANCELLED is only allowed from PENDING.
 */
public enum OrderStatus {
    PENDING, PREPARING, READY, COLLECTED, CANCELLED;

    /**
     * Checks whether an order may move from this status to the next one.
     *
     * @param next the status we want to move to
     * @return true if the move follows business rule 1
     */
    public boolean canMoveTo(OrderStatus next) {
        switch (this) {
            case PENDING:
                return next == PREPARING || next == CANCELLED;
            case PREPARING:
                return next == READY;
            case READY:
                return next == COLLECTED;
            default:
                return false; // COLLECTED and CANCELLED are final
        }
    }

    /**
     * @return the normal next status in the flow, or null if this is a final status
     */
    public OrderStatus nextInFlow() {
        switch (this) {
            case PENDING:
                return PREPARING;
            case PREPARING:
                return READY;
            case READY:
                return COLLECTED;
            default:
                return null;
        }
    }
}
