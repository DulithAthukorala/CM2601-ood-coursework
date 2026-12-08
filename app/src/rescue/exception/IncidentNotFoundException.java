/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Raised when an incident ID does not exist.
 */
package rescue.exception;

/**
 * Thrown when no incident exists with the requested ID.
 */
public class IncidentNotFoundException extends RescueSystemException {

    /**
     * Creates the exception with a message.
     *
     * @param message description of the problem
     */
    public IncidentNotFoundException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message description of the problem
     * @param cause   the exception that caused this one
     */
    public IncidentNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
