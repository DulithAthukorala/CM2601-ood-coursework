/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Manages incidents: reporting, priority, matching, assignment and status updates.
 */
package rescue.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

import rescue.exception.DuplicateIncidentException;
import rescue.exception.IncidentNotFoundException;
import rescue.exception.InvalidStatusTransitionException;
import rescue.exception.InvalidTeamException;
import rescue.exception.RescueSystemException;
import rescue.io.AppLogger;
import rescue.model.AnimalCategory;
import rescue.model.AnimalCondition;
import rescue.model.EquipmentType;
import rescue.model.IncidentStatus;
import rescue.model.Location;
import rescue.model.PriorityLevel;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;
import rescue.model.person.Reporter;
import rescue.model.person.RescueCoordinator;

/**
 * The central service of the system. It stores every incident and coordinates the
 * PriorityCalculator, TeamMatcher and TeamRegistry.
 * <p>
 * Thread safety: incidents are kept in a ConcurrentHashMap, IDs come from an AtomicInteger,
 * and the methods that change assignments are synchronized so that two threads can never
 * assign the same team slot twice.
 */
public class IncidentManager {

    private static final Logger LOG = AppLogger.get(IncidentManager.class);
    private static final String ID_PREFIX = "INC-";

    private final Map<String, RescueIncident> incidents;
    private final AtomicInteger idCounter;
    private final PriorityCalculator priorityCalculator;
    private final TeamMatcher teamMatcher;
    private final TeamRegistry teamRegistry;

    /**
     * @param teamRegistry       the registered teams
     * @param priorityCalculator calculates incident priority
     * @param teamMatcher        finds suitable teams
     */
    public IncidentManager(TeamRegistry teamRegistry, PriorityCalculator priorityCalculator, TeamMatcher teamMatcher) {
        this.incidents = new ConcurrentHashMap<>();
        this.idCounter = new AtomicInteger(0);
        this.teamRegistry = teamRegistry;
        this.priorityCalculator = priorityCalculator;
        this.teamMatcher = teamMatcher;
    }

    /**
     * Overloaded constructor that uses the default calculator and matcher.
     *
     * @param teamRegistry the registered teams
     */
    public IncidentManager(TeamRegistry teamRegistry) {
        this(teamRegistry, new PriorityCalculator(), new TeamMatcher());
    }

    // ------------------------------------------------------------------ reporting (Feature 1)

    /**
     * Generates the next unique incident ID. AtomicInteger makes this safe when several
     * threads report incidents at the same time.
     *
     * @return an ID such as "INC-0007"
     */
    public String generateIncidentId() {
        return String.format(ID_PREFIX + "%04d", this.idCounter.incrementAndGet());
    }

    /**
     * Reports a new incident: creates it with a new ID, assesses its priority and stores it.
     *
     * @param category            animal category
     * @param species             species (blank = unknown)
     * @param condition           animal condition
     * @param location            location of the incident
     * @param numberOfAnimals     number of animals
     * @param immediateDanger     whether the animal is in immediate danger
     * @param specialRequirements equipment needed
     * @param reporter            the reporter
     * @return the stored incident
     * @throws RescueSystemException if any detail is invalid (missing location, invalid priority data, ...)
     */
    public RescueIncident reportIncident(AnimalCategory category, String species, AnimalCondition condition,
                                         Location location, int numberOfAnimals, boolean immediateDanger,
                                         Set<EquipmentType> specialRequirements, Reporter reporter)
            throws RescueSystemException {
        RescueIncident incident = new RescueIncident(generateIncidentId(), category, species, condition, location,
                numberOfAnimals, immediateDanger, specialRequirements, reporter);
        this.priorityCalculator.assess(incident); // <<include>> Assess Incident Priority
        addIncident(incident);
        LOG.info("Reported " + incident.getId() + " priority " + incident.getPriorityLevel()
                + " (" + incident.getPriorityScore() + ")");
        return incident;
    }

    /**
     * Overloaded version for a quick report of one animal that is not in immediate danger
     * and needs no special equipment.
     *
     * @param category  animal category
     * @param species   species
     * @param condition animal condition
     * @param location  location
     * @param reporter  reporter
     * @return the stored incident
     * @throws RescueSystemException if any detail is invalid
     */
    public RescueIncident reportIncident(AnimalCategory category, String species, AnimalCondition condition,
                                         Location location, Reporter reporter) throws RescueSystemException {
        return reportIncident(category, species, condition, location, 1, false,
                Collections.<EquipmentType>emptySet(), reporter);
    }

    /**
     * Stores an incident (a new one or one loaded from file).
     *
     * @param incident the incident
     * @throws DuplicateIncidentException if an incident with the same ID already exists
     */
    public void addIncident(RescueIncident incident) throws DuplicateIncidentException {
        if (this.incidents.putIfAbsent(incident.getId(), incident) != null) {
            throw new DuplicateIncidentException("Incident ID " + incident.getId() + " already exists.");
        }
        int number = idNumber(incident.getId());
        this.idCounter.accumulateAndGet(number, Math::max); // the next generated ID is always higher
    }

    /**
     * @param id an ID such as "INC-0012"
     * @return its number (12), or 0 if it does not follow the format
     */
    private int idNumber(String id) {
        if (id.startsWith(ID_PREFIX)) {
            try {
                return Integer.parseInt(id.substring(ID_PREFIX.length()));
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------ viewing

    /**
     * @param incidentId the incident ID (case-insensitive)
     * @return the incident
     * @throws IncidentNotFoundException if no incident has this ID
     */
    public RescueIncident getIncident(String incidentId) throws IncidentNotFoundException {
        RescueIncident incident = (incidentId == null) ? null : this.incidents.get(incidentId.trim().toUpperCase());
        if (incident == null) {
            throw new IncidentNotFoundException("No incident found with ID '" + incidentId + "'.");
        }
        return incident;
    }

    /**
     * @return all incidents, highest priority first
     */
    public List<RescueIncident> getAllByPriority() {
        List<RescueIncident> list = new ArrayList<>(this.incidents.values());
        Collections.sort(list); // uses RescueIncident.compareTo
        return list;
    }

    /**
     * Uses a PriorityQueue so the most urgent pending incident always comes out first.
     *
     * @return pending incidents in priority order
     */
    public List<RescueIncident> getPendingByPriority() {
        PriorityQueue<RescueIncident> queue = new PriorityQueue<>();
        for (RescueIncident incident : this.incidents.values()) {
            if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                queue.add(incident);
            }
        }
        List<RescueIncident> ordered = new ArrayList<>();
        while (!queue.isEmpty()) {
            ordered.add(queue.poll());
        }
        return ordered;
    }

    /**
     * @param teamId the team ID
     * @return incidents assigned to the team (active and closed), highest priority first
     */
    public List<RescueIncident> getIncidentsForTeam(String teamId) {
        List<RescueIncident> list = new ArrayList<>();
        for (RescueIncident incident : this.incidents.values()) {
            RescueTeam team = incident.getAssignedTeam();
            if (team != null && team.getId().equalsIgnoreCase(teamId)) {
                list.add(incident);
            }
        }
        Collections.sort(list);
        return list;
    }

    /**
     * @return number of incidents in every status (statuses with none are 0)
     */
    public Map<IncidentStatus, Integer> countByStatus() {
        Map<IncidentStatus, Integer> counts = new EnumMap<>(IncidentStatus.class);
        for (IncidentStatus status : IncidentStatus.values()) {
            counts.put(status, 0);
        }
        for (RescueIncident incident : this.incidents.values()) {
            counts.put(incident.getStatus(), counts.get(incident.getStatus()) + 1);
        }
        return counts;
    }

    /**
     * @return number of incidents at every priority level
     */
    public Map<PriorityLevel, Integer> countByPriority() {
        Map<PriorityLevel, Integer> counts = new EnumMap<>(PriorityLevel.class);
        for (PriorityLevel level : PriorityLevel.values()) {
            counts.put(level, 0);
        }
        for (RescueIncident incident : this.incidents.values()) {
            counts.put(incident.getPriorityLevel(), counts.get(incident.getPriorityLevel()) + 1);
        }
        return counts;
    }

    // ------------------------------------------------------------------ priority (Feature 3)

    /**
     * Re-assesses the priority of one incident (used by the coordinator and the concurrent batch).
     *
     * @param incidentId the incident ID
     * @return the new priority level
     * @throws RescueSystemException if the incident does not exist or its priority data is invalid
     */
    public PriorityLevel assessPriority(String incidentId) throws RescueSystemException {
        return this.priorityCalculator.assess(getIncident(incidentId));
    }

    // ------------------------------------------------------------------ matching and assignment (Feature 4)

    /**
     * Searches for suitable teams for an incident. If none are found the incident simply
     * stays in PENDING_ASSIGNMENT (use case "Keep Incident Pending").
     *
     * @param incidentId the incident ID
     * @return suitable teams, best first (empty if none)
     * @throws IncidentNotFoundException if the incident does not exist
     */
    public List<TeamMatch> findSuitableTeams(String incidentId) throws IncidentNotFoundException {
        RescueIncident incident = getIncident(incidentId);
        List<TeamMatch> matches = this.teamMatcher.findSuitableTeams(incident, this.teamRegistry.getAllTeams());
        if (matches.isEmpty()) {
            LOG.info("No suitable team for " + incident.getId() + "; incident kept pending");
        }
        return matches;
    }

    /**
     * Assigns a team to a pending incident after checking the team is suitable.
     * Synchronized: only one thread at a time can assign, so a team's maximum workload is never exceeded.
     *
     * @param incidentId  the incident ID
     * @param teamId      the team ID
     * @param coordinator the coordinator making the assignment (may be null for automatic batch assignment)
     * @throws RescueSystemException TeamUnavailableException, MissingEquipmentException, InvalidTeamException,
     *                               InvalidStatusTransitionException or IncidentNotFoundException
     */
    public synchronized void assignTeam(String incidentId, String teamId, RescueCoordinator coordinator)
            throws RescueSystemException {
        RescueIncident incident = getIncident(incidentId);
        RescueTeam team = this.teamRegistry.getTeam(teamId);
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new InvalidStatusTransitionException("Incident " + incident.getId() + " is "
                    + incident.getStatus().getLabel() + "; only pending incidents can be assigned.");
        }
        this.teamMatcher.checkAssignable(incident, team);
        incident.assignTeam(team);
        LOG.info("Assigned " + team.getId() + " to " + incident.getId() + " by "
                + (coordinator == null ? "automatic matching" : coordinator.toString()));
    }

    /**
     * Changes the status of an incident.
     *
     * @param incidentId   the incident ID
     * @param next         the new status
     * @param actingTeamId the team making the change, or null when the coordinator makes it
     * @throws RescueSystemException IncidentNotFoundException, InvalidTeamException (not this team's incident)
     *                               or InvalidStatusTransitionException
     */
    public synchronized void updateStatus(String incidentId, IncidentStatus next, String actingTeamId)
            throws RescueSystemException {
        RescueIncident incident = getIncident(incidentId);
        if (actingTeamId != null) {
            RescueTeam assigned = incident.getAssignedTeam();
            if (assigned == null || !assigned.getId().equalsIgnoreCase(actingTeamId)) {
                throw new InvalidTeamException("Incident " + incident.getId() + " is not assigned to team "
                        + actingTeamId + ".");
            }
        }
        IncidentStatus old = incident.getStatus();
        incident.changeStatus(next);
        LOG.info("Status of " + incident.getId() + " changed from " + old + " to " + next);
    }

    /**
     * Re-links an incident loaded from file to its saved team, without the usual checks.
     *
     * @param incident the loaded incident
     * @param teamId   the saved team ID
     * @throws InvalidTeamException if the team does not exist
     */
    public void restoreAssignment(RescueIncident incident, String teamId) throws InvalidTeamException {
        RescueTeam team = this.teamRegistry.getTeam(teamId);
        try {
            incident.restoreTeam(team);
        } catch (IllegalStateException e) {
            throw new InvalidTeamException("Team " + teamId + " is over its maximum workload: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ access

    public TeamRegistry getTeamRegistry() {
        return this.teamRegistry;
    }

    public TeamMatcher getTeamMatcher() {
        return this.teamMatcher;
    }

    public PriorityCalculator getPriorityCalculator() {
        return this.priorityCalculator;
    }

    /**
     * @return a copy of all incidents (unordered)
     */
    public List<RescueIncident> getAllIncidents() {
        return new ArrayList<>(this.incidents.values());
    }

    public int size() {
        return this.incidents.size();
    }

    /**
     * Removes all incidents and resets the ID counter (used before reloading data).
     */
    public void clear() {
        this.incidents.clear();
        this.idCounter.set(0);
    }
}
