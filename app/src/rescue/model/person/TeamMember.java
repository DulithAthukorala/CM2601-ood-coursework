/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * A member of a rescue team.
 */
package rescue.model.person;

/**
 * A member of a rescue team. Team members are created only by RescueTeam.addMember(),
 * so they belong to exactly one team (composition).
 */
public class TeamMember extends Person {

    private String role;

    /**
     * @param name  member name
     * @param phone phone number
     * @param role  role in the team, e.g. "Team Leader"
     */
    public TeamMember(String name, String phone, String role) {
        super(name, phone);
        setRole(role);
    }

    /**
     * @param role role in the team; blank becomes "Rescuer"
     */
    public void setRole(String role) {
        if (role == null || role.trim().isEmpty()) {
            this.role = "Rescuer";
        } else {
            this.role = role.trim();
        }
    }

    @Override
    public String getRole() {
        return this.role;
    }

    /**
     * @return the member as "name|phone|role" for the teams CSV file
     */
    public String toCsv() {
        return getName() + "|" + getPhone() + "|" + this.role;
    }
}
