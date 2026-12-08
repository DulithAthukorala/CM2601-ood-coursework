/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Condition of a reported animal, with its severity points.
 */
package rescue.model;

import rescue.exception.InvalidPriorityException;

/**
 * Condition of the reported animal. Each condition carries severity points used by the priority score.
 */
public enum AnimalCondition {
    INJURED(40), TRAPPED(35), ABANDONED(25), DISPLACED(15);

    private final int severityPoints;

    AnimalCondition(int severityPoints) {
        this.severityPoints = severityPoints;
    }

    /**
     * @return the points this condition adds to the priority score
     */
    public int getSeverityPoints() {
        return this.severityPoints;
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
    public static AnimalCondition fromString(String text) throws InvalidPriorityException {
        String key = EnumText.normalise(text);
        for (AnimalCondition value : values()) {
            if (value.name().equals(key)) {
                return value;
            }
        }
        throw new InvalidPriorityException("Invalid animal condition '" + text + "'. Expected one of: " + EnumText.options(values()));
    }
}
