/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Brief Feature 6(h): assigning an unavailable team.
 */
package rescue.exception;

/**
 * Thrown when a team is unavailable or already has its maximum number of incidents.
 */
public class TeamUnavailableException extends RescueSystemException {

    /**
     * Creates the exception with a message.
     *
     * @param message description of the problem
     */
    public TeamUnavailableException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message description of the problem
     * @param cause   the exception that caused this one
     */
    public TeamUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
