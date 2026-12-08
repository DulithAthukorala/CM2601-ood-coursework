/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Type of location, with its environmental risk and required skill.
 */
package rescue.model;

import rescue.exception.InvalidPriorityException;

/**
 * The kind of place where an incident happens. Each environment adds risk points to the
 * priority score and some need a specialist skill (for example rope access on a rooftop).
 */
public enum EnvironmentType {
    ROAD(15, RescueSkill.TRAFFIC_MANAGEMENT),
    WATER(15, RescueSkill.WATER_RESCUE),
    ROOFTOP(12, RescueSkill.ROPE_ACCESS),
    TREE(10, RescueSkill.ROPE_ACCESS),
    RESIDENTIAL(5, null),
    PARK(2, null);

    private final int riskPoints;
    private final RescueSkill requiredSkill;

    EnvironmentType(int riskPoints, RescueSkill requiredSkill) {
        this.riskPoints = riskPoints;
        this.requiredSkill = requiredSkill;
    }

    /**
     * @return the points this environment adds to the priority score
     */
    public int getRiskPoints() {
        return this.riskPoints;
    }

    /**
     * @return the skill needed to work safely here, or null if no special skill is needed
     */
    public RescueSkill getRequiredSkill() {
        return this.requiredSkill;
    }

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
     * @throws InvalidPriorityException if the text does not match any constant
     */
    public static EnvironmentType fromString(String text) throws InvalidPriorityException {
        String key = EnumText.normalise(text);
        for (EnvironmentType value : values()) {
            if (value.name().equals(key)) {
                return value;
            }
        }
        throw new InvalidPriorityException("Invalid environment '" + text + "'. Expected one of: " + EnumText.options(values()));
    }
}
