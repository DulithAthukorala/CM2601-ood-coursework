/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Brief Feature 6(g): file read/write failure.
 */
package rescue.exception;

/**
 * Thrown when a data file cannot be read or written. The original IOException is kept as the cause.
 */
public class DataFileException extends RescueSystemException {

    /**
     * Creates the exception with a message.
     *
     * @param message description of the problem
     */
    public DataFileException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message description of the problem
     * @param cause   the exception that caused this one
     */
    public DataFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
