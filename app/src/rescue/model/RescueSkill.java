/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Rescue skills a team can have.
 */
package rescue.model;

/**
 * Skills that rescue teams can have and that incidents can require.
 */
public enum RescueSkill {
    AVIAN_HANDLING, REPTILE_HANDLING, MAMMAL_HANDLING, ROPE_ACCESS, WATER_RESCUE, FIRST_AID, TRAFFIC_MANAGEMENT;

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
    public static RescueSkill fromString(String text) throws IllegalArgumentException {
        String key = EnumText.normalise(text);
        for (RescueSkill value : values()) {
            if (value.name().equals(key)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Invalid rescue skill '" + text + "'. Expected one of: " + EnumText.options(values()));
    }
}
