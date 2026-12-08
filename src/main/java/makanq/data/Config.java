package makanq.data;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

/**
 * Reads settings from config.txt (KEY=value, one per line, # for comments).
 * The real API key lives only in this file, which is listed in .gitignore,
 * so it never ends up in the source code or on GitHub.
 *
 * Keys and values are kept in two parallel plain arrays (no HashMap).
 */
public class Config {

    private static final int MAX_SETTINGS = 50;

    private final String fileName;
    private final String[] keys = new String[MAX_SETTINGS];
    private final String[] values = new String[MAX_SETTINGS];
    private int count = 0;
    private boolean fileFound = false;

    /** Reads config.txt from the project folder. */
    public Config() {
        this("config.txt");
    }

    public Config(String fileName) {
        this.fileName = fileName;
        reload();
    }

    /** Reads (or re-reads) the file. A missing file just means no settings. */
    public final void reload() {
        count = 0;
        File file = new File(fileName);
        fileFound = file.exists();
        if (!fileFound) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null && count < MAX_SETTINGS) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue; // not a KEY=value line
                }
                keys[count] = line.substring(0, eq).trim();
                values[count] = line.substring(eq + 1).trim();
                count++;
            }
        } catch (IOException e) {
            System.out.println("Could not read " + fileName + ": " + e.getMessage());
        }
    }

    /**
     * @param key          setting name, e.g. ILMU_API_KEY
     * @param defaultValue returned when the key is missing or blank
     */
    public String get(String key, String defaultValue) {
        for (int i = 0; i < count; i++) {
            if (keys[i].equals(key)) {
                return values[i].isEmpty() ? defaultValue : values[i];
            }
        }
        return defaultValue;
    }

    public boolean isFileFound() {
        return fileFound;
    }

    public String getFileName() {
        return fileName;
    }
}
