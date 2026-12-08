/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Life-cycle states of a rescue incident and the allowed transitions.
 */
package rescue.model;

/**
 * Life-cycle of a rescue incident:
 * PENDING_ASSIGNMENT -> ASSIGNED -> IN_PROGRESS -> COMPLETED, and any open state -> CANCELLED.
 */
public enum IncidentStatus {
    PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED, CANCELLED;

    /**
     * Checks whether the incident may move from this status to the next one.
     *
     * @param next the requested status
     * @return true if the transition is allowed
     */
    public boolean canMoveTo(IncidentStatus next) {
        switch (this) {
            case PENDING_ASSIGNMENT:
                return next == ASSIGNED || next == CANCELLED;
            case ASSIGNED:
                return next == IN_PROGRESS || next == CANCELLED;
            case IN_PROGRESS:
                return next == COMPLETED || next == CANCELLED;
            default:
                return false; // COMPLETED and CANCELLED are final states
        }
    }

    /**
     * @return true while a team is working on the incident (ASSIGNED or IN_PROGRESS)
     */
    public boolean isActive() {
        return this == ASSIGNED || this == IN_PROGRESS;
    }

    /**
     * @return true when the incident is finished (COMPLETED or CANCELLED)
     */
    public boolean isClosed() {
        return this == COMPLETED || this == CANCELLED;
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
     * @throws IllegalArgumentException if the text does not match any constant
     */
    public static IncidentStatus fromString(String text) throws IllegalArgumentException {
        String key = EnumText.normalise(text);
        for (IncidentStatus value : values()) {
            if (value.name().equals(key)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Invalid incident status '" + text + "'. Expected one of: " + EnumText.options(values()));
    }
}
