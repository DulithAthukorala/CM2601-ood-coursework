/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Interface for objects that can be written as one CSV row.
 */
package rescue.model;

/**
 * Implemented by objects that can be saved as a single row of a CSV file.
 */
public interface CsvSerializable {

    /**
     * @return this object as one CSV row (no line break)
     */
    String toCsvRow();
}
