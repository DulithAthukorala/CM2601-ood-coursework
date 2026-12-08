/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * A rescue team profile: members, capabilities, equipment, status and workload.
 */
package rescue.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import rescue.exception.InvalidTeamException;
import rescue.io.CsvUtil;
import rescue.model.person.TeamMember;

/**
 * A rescue team (brief Feature 2).
 * <ul>
 *   <li>Composition with {@link TeamMember}: members are created by {@link #addMember} and live only in this team.</li>
 *   <li>Aggregation with {@link Equipment}: equipment is created outside and added to the team.</li>
 *   <li>Bi-directional association with {@link RescueIncident}: the incidents the team is working on.</li>
 * </ul>
 */
public class RescueTeam implements Identifiable, CsvSerializable {

    /** Team IDs are "T" followed by at least two digits, e.g. T01. */
    public static final String ID_PATTERN = "T\\d{2,}";

    private final String teamId;
    private String name;
    private int maxIncidents;
    private TeamStatus status;
    private final List<TeamMember> members;
    private final Set<AnimalCategory> categories;
    private final Set<RescueSkill> skills;
    private final List<Equipment> equipment;
    private final List<RescueIncident> activeIncidents;

    /**
     * Creates a team with no members, skills or equipment. New teams start AVAILABLE with workload 0.
     *
     * @param teamId       team ID such as "T01"
     * @param name         team name
     * @param maxIncidents maximum number of incidents the team can handle at the same time
     * @throws InvalidTeamException if any value is invalid
     */
    public RescueTeam(String teamId, String name, int maxIncidents) throws InvalidTeamException {
        if (teamId == null || !teamId.trim().toUpperCase().matches(ID_PATTERN)) {
            throw new InvalidTeamException("Invalid team ID '" + teamId + "'. Use T followed by digits, e.g. T07.");
        }
        this.teamId = teamId.trim().toUpperCase();
        setName(name);
        setMaxIncidents(maxIncidents);
        this.status = TeamStatus.AVAILABLE;
        this.members = new ArrayList<>();
        this.categories = EnumSet.noneOf(AnimalCategory.class);
        this.skills = EnumSet.noneOf(RescueSkill.class);
        this.equipment = new ArrayList<>();
        this.activeIncidents = new ArrayList<>();
    }

    // ------------------------------------------------------------------ basic properties

    @Override
    public String getId() {
        return this.teamId;
    }

    public String getName() {
        return this.name;
    }

    /**
     * @param name team name, must not be blank
     * @throws InvalidTeamException if the name is blank
     */
    public void setName(String name) throws InvalidTeamException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidTeamException("Team name must not be empty.");
        }
        this.name = name.trim();
    }

    public int getMaxIncidents() {
        return this.maxIncidents;
    }

    /**
     * @param maxIncidents maximum simultaneous incidents (1 to 10)
     * @throws InvalidTeamException if the value is out of range
     */
    public void setMaxIncidents(int maxIncidents) throws InvalidTeamException {
        if (maxIncidents < 1 || maxIncidents > 10) {
            throw new InvalidTeamException("Maximum simultaneous incidents must be between 1 and 10.");
        }
        this.maxIncidents = maxIncidents;
    }

    public TeamStatus getStatus() {
        return this.status;
    }

    /**
     * Changes the team status as requested by the team or coordinator.
     * A team cannot become UNAVAILABLE while it still has active incidents.
     * Asking for AVAILABLE gives ASSIGNED instead if the team is already full.
     *
     * @param newStatus AVAILABLE or UNAVAILABLE
     * @throws InvalidTeamException if the change is not allowed
     */
    public synchronized void setStatus(TeamStatus newStatus) throws InvalidTeamException {
        if (newStatus == null) {
            throw new InvalidTeamException("Team status is required.");
        }
        if (newStatus == TeamStatus.ASSIGNED) {
            throw new InvalidTeamException("ASSIGNED is set automatically when the team reaches its maximum workload.");
        }
        if (newStatus == TeamStatus.UNAVAILABLE && !this.activeIncidents.isEmpty()) {
            throw new InvalidTeamException("Team " + this.teamId + " still has "
                    + this.activeIncidents.size() + " active incident(s) and cannot become unavailable.");
        }
        if (newStatus == TeamStatus.AVAILABLE && !hasCapacity()) {
            this.status = TeamStatus.ASSIGNED;
        } else {
            this.status = newStatus;
        }
    }

    // ------------------------------------------------------------------ members (composition)

    /**
     * Creates a new member inside this team (composition: the team creates and owns its members).
     *
     * @param name  member name
     * @param phone member phone number
     * @param role  member role, e.g. "Team Leader"
     * @return the new member
     */
    public TeamMember addMember(String name, String phone, String role) {
        TeamMember member = new TeamMember(name, phone, role);
        this.members.add(member);
        return member;
    }

    /**
     * @param memberName name of the member to remove
     * @return true if a member was removed
     */
    public boolean removeMember(String memberName) {
        for (int i = 0; i < this.members.size(); i++) {
            if (this.members.get(i).getName().equalsIgnoreCase(memberName)) {
                this.members.remove(i);
                return true;
            }
        }
        return false;
    }

    /**
     * @return a read-only view of the members
     */
    public List<TeamMember> getMembers() {
        return Collections.unmodifiableList(this.members);
    }

    // ------------------------------------------------------------------ capabilities

    public void addCategory(AnimalCategory category) {
        this.categories.add(category);
    }

    public void addSkill(RescueSkill skill) {
        this.skills.add(skill);
    }

    /**
     * Adds equipment (aggregation). If the team already has this type, the quantities are added together.
     *
     * @param item the equipment to add
     */
    public void addEquipment(Equipment item) {
        for (Equipment existing : this.equipment) {
            if (existing.getType() == item.getType()) {
                existing.setQuantity(existing.getQuantity() + item.getQuantity());
                return;
            }
        }
        this.equipment.add(item);
    }

    /**
     * @param type the equipment type to remove
     * @return the removed equipment (so it can be given to another team), or null if the team did not have it
     */
    public Equipment removeEquipment(EquipmentType type) {
        for (int i = 0; i < this.equipment.size(); i++) {
            if (this.equipment.get(i).getType() == type) {
                return this.equipment.remove(i);
            }
        }
        return null;
    }

    public Set<AnimalCategory> getCategories() {
        return Collections.unmodifiableSet(this.categories);
    }

    public Set<RescueSkill> getSkills() {
        return Collections.unmodifiableSet(this.skills);
    }

    public List<Equipment> getEquipment() {
        return Collections.unmodifiableList(this.equipment);
    }

    public boolean canHandle(AnimalCategory category) {
        return this.categories.contains(category);
    }

    public boolean hasSkill(RescueSkill skill) {
        return this.skills.contains(skill);
    }

    /**
     * @param required the skills needed
     * @return true if the team has every one of them
     */
    public boolean hasAllSkills(Set<RescueSkill> required) {
        return this.skills.containsAll(required);
    }

    public boolean hasEquipment(EquipmentType type) {
        for (Equipment item : this.equipment) {
            if (item.getType() == type) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAllEquipment(Set<EquipmentType> required) {
        return getMissingEquipment(required).isEmpty();
    }

    /**
     * @param required the equipment needed
     * @return the equipment types the team does not have (empty if it has all)
     */
    public Set<EquipmentType> getMissingEquipment(Set<EquipmentType> required) {
        Set<EquipmentType> missing = EnumSet.noneOf(EquipmentType.class);
        for (EquipmentType type : required) {
            if (!hasEquipment(type)) {
                missing.add(type);
            }
        }
        return missing;
    }

    // ------------------------------------------------------------------ workload

    /**
     * @return the number of incidents the team is currently working on
     */
    public synchronized int getWorkload() {
        return this.activeIncidents.size();
    }

    /**
     * @return how many more incidents the team can take
     */
    public synchronized int getSpareCapacity() {
        return this.maxIncidents - this.activeIncidents.size();
    }

    public synchronized boolean hasCapacity() {
        return this.activeIncidents.size() < this.maxIncidents;
    }

    /**
     * @return true if the team is not unavailable and still has spare capacity
     */
    public synchronized boolean isAvailableForWork() {
        return this.status != TeamStatus.UNAVAILABLE && hasCapacity();
    }

    /**
     * Adds an incident to the team's workload. Called by {@link RescueIncident#assignTeam(RescueTeam)}
     * so both sides of the association stay consistent. Synchronized so two threads
     * cannot push the team past its maximum at the same time.
     *
     * @param incident the incident to add
     * @throws IllegalStateException if the team is already full
     */
    public synchronized void addIncident(RescueIncident incident) {
        if (this.activeIncidents.contains(incident)) {
            return;
        }
        if (!hasCapacity()) {
            throw new IllegalStateException("Team " + this.teamId + " is already at its maximum workload.");
        }
        this.activeIncidents.add(incident);
        if (!hasCapacity()) {
            this.status = TeamStatus.ASSIGNED;
        }
    }

    /**
     * Removes a finished or cancelled incident. A full team becomes AVAILABLE again.
     *
     * @param incident the incident to remove
     */
    public synchronized void removeIncident(RescueIncident incident) {
        this.activeIncidents.remove(incident);
        if (this.status == TeamStatus.ASSIGNED && hasCapacity()) {
            this.status = TeamStatus.AVAILABLE;
        }
    }

    /**
     * @return a copy of the active incidents
     */
    public synchronized List<RescueIncident> getActiveIncidents() {
        return new ArrayList<>(this.activeIncidents);
    }

    // ------------------------------------------------------------------ validation and output

    /**
     * Checks that the profile is complete before the team is registered.
     *
     * @throws InvalidTeamException if the team has no members or no animal categories
     */
    public void validate() throws InvalidTeamException {
        if (this.members.isEmpty()) {
            throw new InvalidTeamException("Team " + this.teamId + " must have at least one member.");
        }
        if (this.categories.isEmpty()) {
            throw new InvalidTeamException("Team " + this.teamId + " must handle at least one animal category.");
        }
    }

    @Override
    public String toCsvRow() {
        StringBuilder memberText = new StringBuilder();
        for (TeamMember member : this.members) {
            if (memberText.length() > 0) {
                memberText.append(';');
            }
            memberText.append(member.toCsv());
        }
        StringBuilder equipmentText = new StringBuilder();
        for (Equipment item : this.equipment) {
            if (equipmentText.length() > 0) {
                equipmentText.append(';');
            }
            equipmentText.append(item.toCsv());
        }
        return CsvUtil.join(this.teamId, this.name, this.status.name(), String.valueOf(this.maxIncidents),
                CsvUtil.joinEnums(this.categories), CsvUtil.joinEnums(this.skills),
                equipmentText.toString(), memberText.toString());
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RescueTeam)) {
            return false;
        }
        return this.teamId.equals(((RescueTeam) other).teamId);
    }

    @Override
    public int hashCode() {
        return this.teamId.hashCode();
    }

    @Override
    public String toString() {
        return this.teamId + " " + this.name + " [" + this.status.getLabel() + ", "
                + getWorkload() + "/" + this.maxIncidents + "]";
    }
}
