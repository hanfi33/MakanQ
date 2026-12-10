package makanq;

import java.awt.GraphicsEnvironment;
import java.util.Scanner;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import makanq.gui.MainFrame;
import makanq.service.AppContext;
import makanq.ui.ConsoleMenu;
import makanq.ui.InputHelper;

/**
 * Starting point of MakanQ.
 * Asks whether to start the Swing GUI or the console (text) version.
 * You can also pass "gui" or "console" as a program argument to skip the question.
 * Both versions share the same AppContext, so they use the same rules and files.
 */
public class Main {

    public static void main(String[] args) {
        // Always write and read numbers as 3.50, even on computers set to use a decimal comma
        java.util.Locale.setDefault(java.util.Locale.US);
        AppContext app = new AppContext();
        for (int i = 0; i < app.getStore().getWarningCount(); i++) {
            System.out.println("[DATA] " + app.getStore().getWarning(i));
        }

        Scanner scanner = new Scanner(System.in); // the ONE shared Scanner
        InputHelper input = new InputHelper(scanner);

        int mode;
        if (args.length > 0 && args[0].equalsIgnoreCase("console")) {
            mode = 1;
        } else if (args.length > 0 && args[0].equalsIgnoreCase("gui")) {
            mode = 2;
        } else {
            System.out.println("MakanQ - choose how to run:");
            System.out.println("1. Console mode (text menu)");
            System.out.println("2. GUI mode (window)");
            mode = input.readInt("Choose 1 or 2: ", 1, 2);
        }

        if (mode == 2 && GraphicsEnvironment.isHeadless()) {
            System.out.println("No screen available - starting console mode instead.");
            mode = 1;
        }

        if (mode == 1) {
            new ConsoleMenu(app, input).run();
        } else {
            // Swing must run on the Event Dispatch Thread
            SwingUtilities.invokeLater(() -> {
                try {
                    UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
                } catch (Exception e) {
                    // keep the default look and feel
                }
                new MainFrame(app).setVisible(true);
            });
        }
    }
}
