package makanq.ai;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;

/**
 * Appends every AI reply that is shown to a user to ai_log.txt, with the
 * time, the user, the feature and the model used.
 */
public class AILogger {

    private static final String LOG_FILE = "ai_log.txt";

    /** Utility class. */
    private AILogger() {
    }

    /**
     * Adds one entry to ai_log.txt (the file is created if missing).
     *
     * @param username who saw the reply
     * @param feature  which feature asked the AI
     * @param model    the AI model name
     * @param reply    the text that was shown
     */
    public static void log(String username, String feature, String model, String reply) {
        // FileWriter(..., true) = append mode, so old entries are kept
        try (PrintWriter out = new PrintWriter(new FileWriter(LOG_FILE, true))) {
            out.println("==== " + LocalDateTime.now().withNano(0).toString().replace('T', ' ')
                    + " | user=" + username + " | feature=" + feature + " | model=" + model);
            out.println(reply);
            out.println();
        } catch (IOException e) {
            System.out.println("Could not write " + LOG_FILE + ": " + e.getMessage());
        }
    }
}
