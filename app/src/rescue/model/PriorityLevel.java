/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Priority categories and their score bands.
 */
package rescue.model;

import rescue.exception.InvalidPriorityException;

/**
 * Priority categories. A score of at least the minimum of a level belongs to that level.
 */
public enum PriorityLevel {
    CRITICAL(75), HIGH(55), MEDIUM(35), LOW(0);

    private final int minimumScore;

    PriorityLevel(int minimumScore) {
        this.minimumScore = minimumScore;
    }

    /**
     * @return the lowest score that belongs to this level
     */
    public int getMinimumScore() {
        return this.minimumScore;
    }

    /**
     * Maps a priority score to its level (constants are declared from highest to lowest).
     *
     * @param score a score between 0 and 100
     * @return the matching priority level
     */
    public static PriorityLevel fromScore(int score) {
        for (PriorityLevel level : values()) {
            if (score >= level.minimumScore) {
                return level;
            }
        }
        return LOW;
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
    public static PriorityLevel fromString(String text) throws InvalidPriorityException {
        String key = EnumText.normalise(text);
        for (PriorityLevel value : values()) {
            if (value.name().equals(key)) {
                return value;
            }
        }
        throw new InvalidPriorityException("Invalid priority level '" + text + "'. Expected one of: " + EnumText.options(values()));
    }
}
