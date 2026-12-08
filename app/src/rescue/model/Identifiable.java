/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Interface for objects that have a unique identifier.
 */
package rescue.model;

/**
 * Implemented by every object that has a unique ID (incidents and teams).
 */
public interface Identifiable {

    /**
     * @return the unique identifier of this object
     */
    String getId();
}
