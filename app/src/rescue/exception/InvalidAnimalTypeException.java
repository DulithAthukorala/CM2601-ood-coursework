/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Brief Feature 6(a): invalid animal type.
 */
package rescue.exception;

/**
 * Thrown when an animal type is not one of the supported categories (bird, reptile, mammal).
 */
public class InvalidAnimalTypeException extends RescueSystemException {

    /**
     * Creates the exception with a message.
     *
     * @param message description of the problem
     */
    public InvalidAnimalTypeException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message description of the problem
     * @param cause   the exception that caused this one
     */
    public InvalidAnimalTypeException(String message, Throwable cause) {
        super(message, cause);
    }
}
