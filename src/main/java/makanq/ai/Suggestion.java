package makanq.ai;

import java.time.LocalTime;

/**
 * One promotion idea produced by SalesAnalyzer's smart rules.
 * It can be turned into a real Promotion with one click / confirmation.
 */
public class Suggestion {

    /** Item is a best seller and rising. */
    public static final String STAR = "STAR";
    /** Less than half of the prepared portions sell - food waste risk. */
    public static final String SLOW = "SLOW";
    /** Sales dropped more than 25% week on week. */
    public static final String DECLINING = "DECLINING";
    /** Most sales happen in one hour - long queue. */
    public static final String PEAK_HOUR = "PEAK-HOUR";

    private final String itemId;
    private final String itemName;
    private final String type;
    private final String reason;
    private final int percentOff;
    private final LocalTime windowStart;
    private final LocalTime windowEnd;
    private final int portionsSaved;

    public Suggestion(String itemId, String itemName, String type, String reason, int percentOff,
            LocalTime windowStart, LocalTime windowEnd, int portionsSaved) {
        this.itemId = itemId;
        this.itemName = itemName;
        this.type = type;
        this.reason = reason;
        this.percentOff = percentOff;
        this.windowStart = windowStart;
        this.windowEnd = windowEnd;
        this.portionsSaved = portionsSaved;
    }

    /** @return a short action sentence, e.g. "20% off Kuih Lapis, 13:00-15:00" */
    public String getActionText() {
        return percentOff + "% off " + itemName + ", " + getTimeWindowText();
    }

    public String getTimeWindowText() {
        return windowStart + "-" + windowEnd;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s%n      Why: %s%n      Est. food saved: %d portion(s)",
                type, getActionText(), reason, portionsSaved);
    }

    public String getItemId() {
        return itemId;
    }

    public String getItemName() {
        return itemName;
    }

    public String getType() {
        return type;
    }

    public String getReason() {
        return reason;
    }

    public int getPercentOff() {
        return percentOff;
    }

    public LocalTime getWindowStart() {
        return windowStart;
    }

    public LocalTime getWindowEnd() {
        return windowEnd;
    }

    public int getPortionsSaved() {
        return portionsSaved;
    }
}
