/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Brief Feature 6(b): invalid priority information.
 */
package rescue.exception;

/**
 * Thrown when the information used to calculate a priority (condition, number of animals,
 * environment or priority level) is missing or invalid.
 */
public class InvalidPriorityException extends RescueSystemException {

    /**
     * Creates the exception with a message.
     *
     * @param message description of the problem
     */
    public InvalidPriorityException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message description of the problem
     * @param cause   the exception that caused this one
     */
    public InvalidPriorityException(String message, Throwable cause) {
        super(message, cause);
    }
}
