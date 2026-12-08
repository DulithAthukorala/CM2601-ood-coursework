/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Rejects an illegal change of incident status.
 */
package rescue.exception;

/**
 * Thrown when an incident status change is not allowed, for example Pending to Completed.
 */
public class InvalidStatusTransitionException extends RescueSystemException {

    /**
     * Creates the exception with a message.
     *
     * @param message description of the problem
     */
    public InvalidStatusTransitionException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message description of the problem
     * @param cause   the exception that caused this one
     */
    public InvalidStatusTransitionException(String message, Throwable cause) {
        super(message, cause);
    }
}
