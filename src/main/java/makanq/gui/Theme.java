package makanq.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;

/**
 * One place for every colour, font and spacing value used by the GUI,
 * so all screens look consistent.
 */
public final class Theme {

    // warm, food-themed palette
    public static final Color PRIMARY = new Color(0xD9480F);        // sambal orange
    public static final Color PRIMARY_DARK = new Color(0xB03A0B);
    public static final Color PRIMARY_LIGHT = new Color(0xFFE8D9);
    public static final Color BACKGROUND = new Color(0xFFF8F1);     // light cream
    public static final Color SURFACE = Color.WHITE;
    public static final Color BORDER = new Color(0xEADFD4);
    public static final Color TEXT = new Color(0x2B2118);
    public static final Color MUTED = new Color(0x7A6E64);
    public static final Color ROW_ALT = new Color(0xFFFAF5);
    public static final Color SELECTION = new Color(0xFFD8C2);

    // status colours
    public static final Color GREEN = new Color(0x2B8A3E);
    public static final Color GREEN_BG = new Color(0xE3F5E6);
    public static final Color AMBER = new Color(0xB35C00);
    public static final Color AMBER_BG = new Color(0xFFF0D6);
    public static final Color RED = new Color(0xC92A2A);
    public static final Color RED_BG = new Color(0xFDE2E2);
    public static final Color BLUE = new Color(0x1864AB);
    public static final Color BLUE_BG = new Color(0xDDEBFA);
    public static final Color GREY_BG = new Color(0xEDEAE6);

    // spacing
    public static final int PAD = 12;
    public static final int PAD_LARGE = 20;
    public static final int RADIUS = 14;

    // fonts: Segoe UI on Windows, otherwise the default sans-serif
    private static final String FAMILY = pickFamily();
    public static final Font BODY = new Font(FAMILY, Font.PLAIN, 14);
    public static final Font BODY_BOLD = new Font(FAMILY, Font.BOLD, 14);
    public static final Font SMALL = new Font(FAMILY, Font.PLAIN, 12);
    public static final Font SMALL_BOLD = new Font(FAMILY, Font.BOLD, 12);
    public static final Font HEADING = new Font(FAMILY, Font.BOLD, 20);
    public static final Font TITLE = new Font(FAMILY, Font.BOLD, 30);
    public static final Font BIG_NUMBER = new Font(FAMILY, Font.BOLD, 26);
    public static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    /** Utility class. */
    private Theme() {
    }

    private static String pickFamily() {
        try {
            String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            for (int i = 0; i < names.length; i++) {
                if (names[i].equals("Segoe UI")) {
                    return "Segoe UI";
                }
            }
        } catch (RuntimeException e) {
            // headless or unusual system: fall through to the default
        }
        return Font.SANS_SERIF;
    }
}
