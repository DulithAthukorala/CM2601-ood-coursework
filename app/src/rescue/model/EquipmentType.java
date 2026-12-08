/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Types of rescue equipment.
 */
package rescue.model;

/**
 * Types of equipment a team can carry and an incident can require.
 */
public enum EquipmentType {
    ANIMAL_CARRIER, CLIMBING_GEAR, LADDER, NET, BOAT, SNAKE_HOOK, PROTECTIVE_GLOVES, FIRST_AID_KIT, TRAFFIC_CONES;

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
     * @throws IllegalArgumentException if the text does not match any constant
     */
    public static EquipmentType fromString(String text) throws IllegalArgumentException {
        String key = EnumText.normalise(text);
        for (EquipmentType value : values()) {
            if (value.name().equals(key)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Invalid equipment type '" + text + "'. Expected one of: " + EnumText.options(values()));
    }
}
