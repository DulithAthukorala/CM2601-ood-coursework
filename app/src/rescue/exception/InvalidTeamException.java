/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Brief Feature 6(d): invalid team information.
 */
package rescue.exception;

/**
 * Thrown when rescue team information is invalid, a team cannot be found,
 * or a team does not match the needs of an incident.
 */
public class InvalidTeamException extends RescueSystemException {

    /**
     * Creates the exception with a message.
     *
     * @param message description of the problem
     */
    public InvalidTeamException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message description of the problem
     * @param cause   the exception that caused this one
     */
    public InvalidTeamException(String message, Throwable cause) {
        super(message, cause);
    }
}
