/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Signals that the console input has ended.
 */
package rescue.ui;

/**
 * Thrown when there is no more console input (for example the input stream was closed).
 * It is unchecked because it can happen at any prompt; ConsoleUI catches it, saves and exits.
 */
public class InputClosedException extends RuntimeException {

    public InputClosedException() {
        super("No more input.");
    }
}
