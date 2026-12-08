/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Stores the registered rescue teams.
 */
package rescue.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

import rescue.exception.InvalidTeamException;
import rescue.io.AppLogger;
import rescue.model.RescueTeam;

/**
 * Holds every registered rescue team, keyed by team ID (aggregation: teams exist on their own).
 * A ConcurrentHashMap is used because worker threads read teams while the coordinator may add new ones.
 */
public class TeamRegistry {

    private static final Logger LOG = AppLogger.get(TeamRegistry.class);

    private final Map<String, RescueTeam> teams;

    public TeamRegistry() {
        this.teams = new ConcurrentHashMap<>();
    }

    /**
     * Registers a new team after validating its profile.
     *
     * @param team the team to register
     * @throws InvalidTeamException if the profile is incomplete or the team ID already exists
     */
    public void registerTeam(RescueTeam team) throws InvalidTeamException {
        if (team == null) {
            throw new InvalidTeamException("Team information is missing.");
        }
        team.validate();
        if (this.teams.putIfAbsent(team.getId(), team) != null) {
            throw new InvalidTeamException("A team with ID " + team.getId() + " already exists.");
        }
        LOG.info("Registered team " + team.getId() + " " + team.getName());
    }

    /**
     * @param teamId the team ID (case-insensitive)
     * @return the team
     * @throws InvalidTeamException if no team has this ID
     */
    public RescueTeam getTeam(String teamId) throws InvalidTeamException {
        RescueTeam team = (teamId == null) ? null : this.teams.get(teamId.trim().toUpperCase());
        if (team == null) {
            throw new InvalidTeamException("No team found with ID '" + teamId + "'.");
        }
        return team;
    }

    public boolean contains(String teamId) {
        return teamId != null && this.teams.containsKey(teamId.trim().toUpperCase());
    }

    /**
     * @return a new list of all teams sorted by ID
     */
    public List<RescueTeam> getAllTeams() {
        List<RescueTeam> list = new ArrayList<>(this.teams.values());
        list.sort(Comparator.comparing(RescueTeam::getId));
        return list;
    }

    /**
     * @return the next free team ID, e.g. "T07"
     */
    public String suggestNextId() {
        int highest = 0;
        for (String id : this.teams.keySet()) {
            highest = Math.max(highest, Integer.parseInt(id.substring(1)));
        }
        return String.format("T%02d", highest + 1);
    }

    public int size() {
        return this.teams.size();
    }

    public void clear() {
        this.teams.clear();
    }
}
