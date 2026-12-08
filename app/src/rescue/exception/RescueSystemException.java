/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Base class of all checked exceptions in the system.
 */
package rescue.exception;

/**
 * Base class of every business-rule exception in the rescue system.
 * It is a checked exception, so the compiler forces callers to handle each error case.
 */
public class RescueSystemException extends Exception {

    /**
     * Creates the exception with a message.
     *
     * @param message description of the problem
     */
    public RescueSystemException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message description of the problem
     * @param cause   the exception that caused this one
     */
    public RescueSystemException(String message, Throwable cause) {
        super(message, cause);
    }
}
