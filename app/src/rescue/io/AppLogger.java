/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Sets up application logging to logs/rescue.log.
 */
package rescue.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Central logging set-up using java.util.logging. Every class gets its logger with
 * {@link #get(Class)}. Log messages go to a file, not to the console, so they do not
 * disturb the menus.
 */
public final class AppLogger {

    /** Parent logger of every class in the "rescue" packages (kept in a field so it is not garbage collected). */
    private static final Logger ROOT = Logger.getLogger("rescue");

    static {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tF %1$tT %4$-7s %3$s - %5$s%6$s%n");
        ROOT.setUseParentHandlers(false); // nothing is printed to the console
    }

    private AppLogger() {
        // utility class
    }

    /**
     * Starts writing log messages to logDir/rescue.log (appending).
     *
     * @param logDir folder for the log file; it is created if needed
     * @return true if file logging started, false if the log file could not be opened
     */
    public static synchronized boolean setup(Path logDir) {
        try {
            Files.createDirectories(logDir);
            FileHandler handler = new FileHandler(logDir.resolve("rescue.log").toString(), true);
            handler.setFormatter(new SimpleFormatter());
            ROOT.addHandler(handler);
            ROOT.setLevel(Level.INFO);
            return true;
        } catch (IOException | SecurityException e) {
            return false; // the application still works without a log file
        }
    }

    /**
     * @param type the class that wants to log
     * @return the logger for that class
     */
    public static Logger get(Class<?> type) {
        return Logger.getLogger(type.getName());
    }
}
