package makanq.model;

/**
 * Small helper with shared validation checks used by the model setters.
 * Keeping the checks in one place avoids repeating the same if-statements.
 */
public final class Validate {

    /** Utility class: no objects needed. */
    private Validate() {
    }

    /**
     * Checks that a text field is not empty and does not contain the
     * characters we use as separators in the .txt files ( | ; : ).
     *
     * @param value     the text to check
     * @param fieldName name shown in the error message
     * @return the trimmed text
     */
    public static String text(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        String v = value.trim();
        if (v.indexOf('|') >= 0 || v.indexOf(';') >= 0 || v.indexOf(':') >= 0) {
            throw new IllegalArgumentException(fieldName + " cannot contain | ; or : characters.");
        }
        return v;
    }

    /**
     * Rounds a money value to 2 decimal places (RM sen).
     */
    public static double money(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
