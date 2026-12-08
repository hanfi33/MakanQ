package makanq.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import makanq.data.Config;

/**
 * Gives the "current" time to the services.
 * Normally this is the real clock. For a live demo outside stall opening
 * hours (e.g. at night) you can set DEMO_TIME=12:30 in config.txt and the
 * app will act as if it is 12:30 today.
 */
public class AppClock {

    private LocalTime demoTime = null;

    public AppClock(Config config) {
        String text = config.get("DEMO_TIME", "");
        if (!text.isEmpty()) {
            try {
                demoTime = LocalTime.parse(text);
            } catch (RuntimeException e) {
                System.out.println("[WARNING] DEMO_TIME in config.txt must look like 12:30 - ignored.");
            }
        }
    }

    /** Creates a clock fixed at a time of day (used by ServiceTest). */
    public AppClock(LocalTime fixedTime) {
        this.demoTime = fixedTime;
    }

    /** @return the current date and time (or today at DEMO_TIME) */
    public LocalDateTime now() {
        if (demoTime != null) {
            return LocalDate.now().atTime(demoTime);
        }
        return LocalDateTime.now().withSecond(0).withNano(0);
    }

    public LocalDate today() {
        return now().toLocalDate();
    }

    public boolean isDemoTime() {
        return demoTime != null;
    }
}
