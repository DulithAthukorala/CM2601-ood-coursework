/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * A reported rescue incident and its life-cycle.
 */
package rescue.model;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import rescue.exception.InvalidAnimalTypeException;
import rescue.exception.InvalidPriorityException;
import rescue.exception.InvalidStatusTransitionException;
import rescue.exception.MissingLocationException;
import rescue.io.CsvUtil;
import rescue.model.animal.Animal;
import rescue.model.person.Reporter;

/**
 * A rescue incident (brief Feature 1).
 * <ul>
 *   <li>Composition with {@link Animal}: the animal is created inside the constructor.</li>
 *   <li>Association with {@link Reporter}: the person who reported it.</li>
 *   <li>Bi-directional association with {@link RescueTeam} (0..1 assigned team), kept consistent by
 *       {@link #assignTeam(RescueTeam)} and {@link #changeStatus(IncidentStatus)}.</li>
 * </ul>
 * Incidents are ordered by priority through {@link Comparable}: the highest score comes first.
 */
public class RescueIncident implements Identifiable, CsvSerializable, Comparable<RescueIncident> {

    private final String incidentId;
    private final Animal animal;
    private final AnimalCondition condition;
    private final Location location;
    private final int numberOfAnimals;
    private final boolean immediateDanger;
    private final Set<EquipmentType> specialRequirements;
    private final Reporter reporter;
    private final LocalDateTime reportedAt;
    private LocalDateTime lastUpdated;
    private IncidentStatus status;
    private int priorityScore;
    private PriorityLevel priorityLevel;
    private RescueTeam assignedTeam;

    /**
     * Creates a newly reported incident. It starts in PENDING_ASSIGNMENT.
     *
     * @param incidentId          unique ID, e.g. "INC-0001"
     * @param category            animal category
     * @param species             species name (blank means unknown)
     * @param condition           condition of the animal
     * @param location            where the incident is
     * @param numberOfAnimals     how many animals are involved (at least 1)
     * @param immediateDanger     whether the animal is in immediate danger
     * @param specialRequirements equipment needed (may be empty)
     * @param reporter            who reported the incident
     * @throws MissingLocationException  if the location is missing
     * @throws InvalidPriorityException   if the condition or number of animals is invalid
     * @throws InvalidAnimalTypeException if the animal category is missing
     */
    public RescueIncident(String incidentId, AnimalCategory category, String species, AnimalCondition condition,
                          Location location, int numberOfAnimals, boolean immediateDanger,
                          Set<EquipmentType> specialRequirements, Reporter reporter)
            throws MissingLocationException, InvalidPriorityException, InvalidAnimalTypeException {
        this(incidentId, category, species, condition, location, numberOfAnimals, immediateDanger,
                specialRequirements, reporter, LocalDateTime.now(), IncidentStatus.PENDING_ASSIGNMENT);
    }

    /**
     * Overloaded constructor used when an incident is loaded from a CSV file.
     *
     * @param incidentId          unique ID
     * @param category            animal category
     * @param species             species name
     * @param condition           condition of the animal
     * @param location            where the incident is
     * @param numberOfAnimals     how many animals (at least 1)
     * @param immediateDanger     whether the animal is in immediate danger
     * @param specialRequirements equipment needed
     * @param reporter            who reported it
     * @param reportedAt          when it was reported
     * @param status              its saved status
     * @throws MissingLocationException  if the location is missing
     * @throws InvalidPriorityException   if the condition or number of animals is invalid
     * @throws InvalidAnimalTypeException if the animal category is missing
     */
    public RescueIncident(String incidentId, AnimalCategory category, String species, AnimalCondition condition,
                          Location location, int numberOfAnimals, boolean immediateDanger,
                          Set<EquipmentType> specialRequirements, Reporter reporter,
                          LocalDateTime reportedAt, IncidentStatus status)
            throws MissingLocationException, InvalidPriorityException, InvalidAnimalTypeException {
        if (incidentId == null || incidentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Incident ID is required.");
        }
        if (location == null) {
            throw new MissingLocationException("The location of the incident is missing.");
        }
        if (condition == null) {
            throw new InvalidPriorityException("The animal condition is missing.");
        }
        if (numberOfAnimals < 1 || numberOfAnimals > 500) {
            throw new InvalidPriorityException("Number of animals must be between 1 and 500.");
        }
        if (reporter == null) {
            throw new IllegalArgumentException("Reporter contact details are required.");
        }
        this.incidentId = incidentId.trim().toUpperCase();
        this.animal = Animal.create(category, species); // composition: the incident creates its animal
        this.condition = condition;
        this.location = location;
        this.numberOfAnimals = numberOfAnimals;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = EnumSet.noneOf(EquipmentType.class);
        if (specialRequirements != null) {
            this.specialRequirements.addAll(specialRequirements);
        }
        this.reporter = reporter;
        this.reportedAt = (reportedAt == null) ? LocalDateTime.now() : reportedAt.truncatedTo(ChronoUnit.SECONDS);
        this.lastUpdated = this.reportedAt;
        this.status = (status == null) ? IncidentStatus.PENDING_ASSIGNMENT : status;
        this.priorityScore = 0;
        this.priorityLevel = PriorityLevel.LOW;
        this.assignedTeam = null;
    }

    // ------------------------------------------------------------------ getters

    @Override
    public String getId() {
        return this.incidentId;
    }

    public Animal getAnimal() {
        return this.animal;
    }

    public AnimalCondition getCondition() {
        return this.condition;
    }

    public Location getLocation() {
        return this.location;
    }

    public int getNumberOfAnimals() {
        return this.numberOfAnimals;
    }

    public boolean isImmediateDanger() {
        return this.immediateDanger;
    }

    public Set<EquipmentType> getSpecialRequirements() {
        return Collections.unmodifiableSet(this.specialRequirements);
    }

    public Reporter getReporter() {
        return this.reporter;
    }

    public LocalDateTime getReportedAt() {
        return this.reportedAt;
    }

    public LocalDateTime getLastUpdated() {
        return this.lastUpdated;
    }

    public synchronized IncidentStatus getStatus() {
        return this.status;
    }

    public synchronized int getPriorityScore() {
        return this.priorityScore;
    }

    public synchronized PriorityLevel getPriorityLevel() {
        return this.priorityLevel;
    }

    /**
     * @return the assigned team, or null if no team has been assigned
     */
    public synchronized RescueTeam getAssignedTeam() {
        return this.assignedTeam;
    }

    /**
     * Skills a team needs for this incident: the animal handling skill, the environment skill
     * (e.g. rope access for a rooftop) and first aid if the animal is injured.
     *
     * @return the required skills
     */
    public Set<RescueSkill> getRequiredSkills() {
        Set<RescueSkill> required = EnumSet.of(this.animal.getRequiredSkill());
        RescueSkill environmentSkill = this.location.getEnvironment().getRequiredSkill();
        if (environmentSkill != null) {
            required.add(environmentSkill);
        }
        if (this.condition == AnimalCondition.INJURED) {
            required.add(RescueSkill.FIRST_AID);
        }
        return required;
    }

    // ------------------------------------------------------------------ priority

    /**
     * Stores the calculated priority.
     *
     * @param score priority score (0 to 100)
     * @param level matching priority level
     * @throws InvalidPriorityException if the score is out of range or the level is missing
     */
    public synchronized void setPriority(int score, PriorityLevel level) throws InvalidPriorityException {
        if (score < 0 || score > 100) {
            throw new InvalidPriorityException("Priority score must be between 0 and 100, got " + score + ".");
        }
        if (level == null) {
            throw new InvalidPriorityException("Priority level is missing.");
        }
        this.priorityScore = score;
        this.priorityLevel = level;
    }

    // ------------------------------------------------------------------ life-cycle

    /**
     * Assigns a team. Also adds this incident to the team's workload so both sides
     * of the association stay consistent.
     *
     * @param team the team to assign
     * @throws InvalidStatusTransitionException if the incident is not pending assignment
     */
    public synchronized void assignTeam(RescueTeam team) throws InvalidStatusTransitionException {
        if (this.status != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new InvalidStatusTransitionException("Incident " + this.incidentId + " is "
                    + this.status.getLabel() + "; only pending incidents can be assigned.");
        }
        team.addIncident(this);
        this.assignedTeam = team;
        this.status = IncidentStatus.ASSIGNED;
        this.lastUpdated = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    /**
     * Re-links a team when data is loaded from file, without changing the status.
     * Only active incidents count towards the team's workload.
     *
     * @param team the team saved for this incident
     */
    public synchronized void restoreTeam(RescueTeam team) {
        if (this.status.isActive()) {
            team.addIncident(this); // may throw if the team is full, before anything is changed here
        }
        this.assignedTeam = team;
    }

    /**
     * Moves the incident to a new status. When it is completed or cancelled,
     * it is removed from the team's workload so the team becomes free again.
     *
     * @param next the new status
     * @throws InvalidStatusTransitionException if the transition is not allowed
     */
    public synchronized void changeStatus(IncidentStatus next) throws InvalidStatusTransitionException {
        if (next == null || !this.status.canMoveTo(next)) {
            throw new InvalidStatusTransitionException("Cannot change incident " + this.incidentId + " from "
                    + this.status.getLabel() + " to " + (next == null ? "nothing" : next.getLabel()) + ".");
        }
        if (next == IncidentStatus.ASSIGNED) {
            throw new InvalidStatusTransitionException("Use 'Assign Rescue Team' to assign incident "
                    + this.incidentId + ".");
        }
        this.status = next;
        this.lastUpdated = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        if (next.isClosed() && this.assignedTeam != null) {
            this.assignedTeam.removeIncident(this);
        }
    }

    // ------------------------------------------------------------------ output and ordering

    @Override
    public synchronized String toCsvRow() {
        return CsvUtil.join(this.incidentId, this.animal.getCategory().name(), this.animal.getSpecies(),
                this.condition.name(), this.location.getDescription(), this.location.getEnvironment().name(),
                String.valueOf(this.numberOfAnimals), this.immediateDanger ? "YES" : "NO",
                CsvUtil.joinEnums(this.specialRequirements), this.reporter.getName(), this.reporter.getPhone(),
                this.reporter.getEmail(), this.reportedAt.toString(), this.status.name(),
                String.valueOf(this.priorityScore), this.priorityLevel.name(),
                this.assignedTeam == null ? "" : this.assignedTeam.getId());
    }

    /**
     * Higher priority score first; for equal scores the incident reported earlier comes first.
     */
    @Override
    public int compareTo(RescueIncident other) {
        int byScore = Integer.compare(other.getPriorityScore(), this.getPriorityScore());
        if (byScore != 0) {
            return byScore;
        }
        int byTime = this.reportedAt.compareTo(other.reportedAt);
        if (byTime != 0) {
            return byTime;
        }
        return this.incidentId.compareTo(other.incidentId);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RescueIncident)) {
            return false;
        }
        return this.incidentId.equals(((RescueIncident) other).incidentId);
    }

    @Override
    public int hashCode() {
        return this.incidentId.hashCode();
    }

    @Override
    public String toString() {
        return this.incidentId + " " + this.animal + " " + this.condition.getLabel() + " at "
                + this.location + " [" + getPriorityLevel().getLabel() + ", " + getStatus().getLabel() + "]";
    }
}
