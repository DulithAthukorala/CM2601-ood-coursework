/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Animal categories handled by the organisation.
 */
package rescue.model;

import rescue.exception.InvalidAnimalTypeException;

/**
 * The animal categories that can be reported and that teams can handle.
 */
public enum AnimalCategory {
    BIRD, REPTILE, MAMMAL;

    /**
     * @return a readable label for menus and reports
     */
    public String getLabel() {
        return EnumText.label(this);
    }

    /**
     * Converts text (case-insensitive, spaces allowed) into a constant.
     *
     * @param text the text to convert
     * @return the matching constant
     * @throws InvalidAnimalTypeException if the text does not match any constant
     */
    public static AnimalCategory fromString(String text) throws InvalidAnimalTypeException {
        String key = EnumText.normalise(text);
        for (AnimalCategory value : values()) {
            if (value.name().equals(key)) {
                return value;
            }
        }
        throw new InvalidAnimalTypeException("Invalid animal type '" + text + "'. Expected one of: " + EnumText.options(values()));
    }
}
