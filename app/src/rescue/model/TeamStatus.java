/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Current status of a rescue team.
 */
package rescue.model;

import rescue.exception.InvalidTeamException;

/**
 * Current status of a rescue team. ASSIGNED means the team has reached its maximum workload.
 */
public enum TeamStatus {
    AVAILABLE, ASSIGNED, UNAVAILABLE;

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
     * @throws InvalidTeamException if the text does not match any constant
     */
    public static TeamStatus fromString(String text) throws InvalidTeamException {
        String key = EnumText.normalise(text);
        for (TeamStatus value : values()) {
            if (value.name().equals(key)) {
                return value;
            }
        }
        throw new InvalidTeamException("Invalid team status '" + text + "'. Expected one of: " + EnumText.options(values()));
    }
}
