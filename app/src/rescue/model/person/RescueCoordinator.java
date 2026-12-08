/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * The staff member who coordinates rescues and assigns teams.
 */
package rescue.model.person;

/**
 * A rescue coordinator: reviews incidents, registers teams and assigns them to incidents.
 */
public class RescueCoordinator extends Person {

    private final String staffId;

    /**
     * @param name    coordinator name
     * @param phone   phone number (optional)
     * @param staffId staff ID such as "S001"
     */
    public RescueCoordinator(String name, String phone, String staffId) {
        super(name, phone);
        if (staffId == null || !staffId.trim().toUpperCase().matches("S\\d{3,}")) {
            throw new IllegalArgumentException("Staff ID must look like S001.");
        }
        this.staffId = staffId.trim().toUpperCase();
    }

    /**
     * Overloaded constructor without a phone number.
     *
     * @param name    coordinator name
     * @param staffId staff ID such as "S001"
     */
    public RescueCoordinator(String name, String staffId) {
        this(name, "", staffId);
    }

    public String getStaffId() {
        return this.staffId;
    }

    @Override
    public String getRole() {
        return "Rescue Coordinator";
    }

    @Override
    public String toString() {
        return getName() + " [" + this.staffId + "]";
    }
}
