/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Brief Feature 6(e): duplicate incident ID.
 */
package rescue.exception;

/**
 * Thrown when an incident with the same ID already exists.
 */
public class DuplicateIncidentException extends RescueSystemException {

    /**
     * Creates the exception with a message.
     *
     * @param message description of the problem
     */
    public DuplicateIncidentException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message description of the problem
     * @param cause   the exception that caused this one
     */
    public DuplicateIncidentException(String message, Throwable cause) {
        super(message, cause);
    }
}
