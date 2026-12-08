/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Brief Feature 6(c): missing location.
 */
package rescue.exception;

/**
 * Thrown when an incident is reported without a location.
 */
public class MissingLocationException extends RescueSystemException {

    /**
     * Creates the exception with a message.
     *
     * @param message description of the problem
     */
    public MissingLocationException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message description of the problem
     * @param cause   the exception that caused this one
     */
    public MissingLocationException(String message, Throwable cause) {
        super(message, cause);
    }
}
