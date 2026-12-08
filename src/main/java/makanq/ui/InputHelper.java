package makanq.ui;

import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Reads keyboard input for the console menu with ONE shared Scanner.
 * Every method loops until the input is valid, so typing letters where a
 * number is expected never crashes the program.
 */
public class InputHelper {

    private final Scanner scanner;

    public InputHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    /** Reads a whole line (may be empty). Ends the program cleanly if input is closed. */
    public String readLine(String prompt) {
        System.out.print(prompt);
        try {
            return scanner.nextLine().trim();
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed. Goodbye!");
            System.exit(0);
            return "";
        }
    }

    /** Reads text that is not empty. */
    public String readNonEmpty(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (!text.isEmpty()) {
                return text;
            }
            System.out.println("  Please type something.");
        }
    }

    /** Reads a whole number between min and max (inclusive). */
    public int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("  Please enter a number from " + min + " to " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  '" + text + "' is not a whole number. Try again.");
            }
        }
    }

    /** Reads a decimal number between min and max (inclusive). */
    public double readDouble(String prompt, double min, double max) {
        while (true) {
            String text = readLine(prompt);
            try {
                double value = Double.parseDouble(text);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.printf("  Please enter a value from %.2f to %.2f.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("  '" + text + "' is not a number. Try again.");
            }
        }
    }

    /** Reads y/yes or n/no. */
    public boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt + " (y/n): ").toLowerCase();
            if (text.equals("y") || text.equals("yes")) {
                return true;
            }
            if (text.equals("n") || text.equals("no")) {
                return false;
            }
            System.out.println("  Please answer y or n.");
        }
    }

    /** Waits for Enter so the user can read the output. */
    public void pause() {
        readLine("\nPress Enter to continue...");
    }
}
