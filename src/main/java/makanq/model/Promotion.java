package makanq.model;

import java.time.LocalDateTime;

/**
 * A percentage discount on one menu item for a period of time.
 * Business rule 8: discount is 1-50%, and only one active promotion per item.
 * fromAI and portionsSaved record promotions created from AI suggestions so
 * the admin can see the estimated food saved (SDG 12).
 * File format (promotions.txt):
 * id|menuItemId|percentOff|start|end|fromAI|portionsSaved
 */
public class Promotion {

    private String id;
    private String menuItemId;
    private int percentOff;
    private LocalDateTime start;
    private LocalDateTime end;
    private boolean fromAI;
    private int portionsSaved;

    public Promotion(String id, String menuItemId, int percentOff, LocalDateTime start,
            LocalDateTime end, boolean fromAI, int portionsSaved) {
        this.id = Validate.text(id, "Promotion ID");
        this.menuItemId = Validate.text(menuItemId, "Item ID");
        setPercentOff(percentOff);
        setPeriod(start, end);
        this.fromAI = fromAI;
        this.portionsSaved = Math.max(0, portionsSaved);
    }

    /** @return true if time falls inside [start, end) */
    public boolean isActiveAt(LocalDateTime time) {
        return !time.isBefore(start) && time.isBefore(end);
    }

    /** @return the discount in RM for a given subtotal */
    public double discountFor(double subtotal) {
        return Validate.money(subtotal * percentOff / 100.0);
    }

    public String toFileString() {
        return id + "|" + menuItemId + "|" + percentOff + "|" + start + "|" + end + "|" + fromAI + "|" + portionsSaved;
    }

    public static Promotion fromFileString(String line) {
        String[] p = line.split("\\|");
        if (p.length < 7) {
            throw new IllegalArgumentException("Not enough fields for a promotion.");
        }
        return new Promotion(p[0], p[1], Integer.parseInt(p[2]), LocalDateTime.parse(p[3]),
                LocalDateTime.parse(p[4]), Boolean.parseBoolean(p[5]), Integer.parseInt(p[6]));
    }

    @Override
    public String toString() {
        return String.format("%-5s item %-5s %2d%% off  %s to %s%s", id, menuItemId, percentOff,
                start.toString().replace('T', ' '), end.toString().replace('T', ' '), fromAI ? "  [AI]" : "");
    }

    // ---------- getters and setters ----------

    public String getId() {
        return id;
    }

    public String getMenuItemId() {
        return menuItemId;
    }

    public int getPercentOff() {
        return percentOff;
    }

    /** Business rule 8: discount must be 1 to 50 percent. */
    public void setPercentOff(int percentOff) {
        if (percentOff < 1 || percentOff > 50) {
            throw new IllegalArgumentException("Discount must be between 1% and 50%.");
        }
        this.percentOff = percentOff;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public void setPeriod(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("Promotion end must be after its start.");
        }
        this.start = start.withSecond(0).withNano(0);
        this.end = end.withSecond(0).withNano(0);
    }

    public boolean isFromAI() {
        return fromAI;
    }

    public int getPortionsSaved() {
        return portionsSaved;
    }
}
