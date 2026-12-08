package makanq.model;

import java.time.LocalTime;

/**
 * A food stall on campus with its location, opening hours and owner.
 * File format (stalls.txt): id|name|location|openTime|closeTime|ownerId
 */
public class Stall {

    private String id;
    private String name;
    private String location;
    private LocalTime openTime;
    private LocalTime closeTime;
    private String ownerId;

    public Stall(String id, String name, String location, LocalTime openTime, LocalTime closeTime, String ownerId) {
        setId(id);
        setName(name);
        setLocation(location);
        setHours(openTime, closeTime);
        setOwnerId(ownerId);
    }

    /**
     * Business rule 5: a stall only takes orders while it is open.
     *
     * @param time the time to check
     * @return true if time is between open (inclusive) and close (exclusive)
     */
    public boolean isOpenAt(LocalTime time) {
        return !time.isBefore(openTime) && time.isBefore(closeTime);
    }

    /** @return the hours as text, e.g. "07:00-15:00" */
    public String getHoursText() {
        return openTime + "-" + closeTime;
    }

    public String toFileString() {
        return id + "|" + name + "|" + location + "|" + openTime + "|" + closeTime + "|" + ownerId;
    }

    public static Stall fromFileString(String line) {
        String[] p = line.split("\\|");
        if (p.length < 6) {
            throw new IllegalArgumentException("Not enough fields for a stall.");
        }
        return new Stall(p[0], p[1], p[2], LocalTime.parse(p[3]), LocalTime.parse(p[4]), p[5]);
    }

    @Override
    public String toString() {
        return String.format("%-5s %-28s %-18s %s", id, name, location, getHoursText());
    }

    // ---------- getters and setters ----------

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = Validate.text(id, "Stall ID");
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Validate.text(name, "Stall name");
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = Validate.text(location, "Location");
    }

    public LocalTime getOpenTime() {
        return openTime;
    }

    public LocalTime getCloseTime() {
        return closeTime;
    }

    /** Sets both times together so we can check that close is after open. */
    public void setHours(LocalTime open, LocalTime close) {
        if (open == null || close == null) {
            throw new IllegalArgumentException("Opening and closing time are required.");
        }
        if (!close.isAfter(open)) {
            throw new IllegalArgumentException("Closing time must be after opening time.");
        }
        this.openTime = open;
        this.closeTime = close;
    }

    public String getOwnerId() {
        return ownerId;
    }

    /** "-" means no owner assigned yet. */
    public void setOwnerId(String ownerId) {
        this.ownerId = Validate.text(ownerId, "Owner ID");
    }
}
