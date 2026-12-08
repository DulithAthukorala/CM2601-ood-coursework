/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Finds and checks suitable rescue teams for an incident.
 */
package rescue.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import rescue.exception.InvalidTeamException;
import rescue.exception.MissingEquipmentException;
import rescue.exception.TeamUnavailableException;
import rescue.model.EnumText;
import rescue.model.EquipmentType;
import rescue.model.RescueIncident;
import rescue.model.RescueSkill;
import rescue.model.RescueTeam;
import rescue.model.TeamStatus;

/**
 * Rescue team matching (brief Feature 4). A team is suitable only if it passes every filter:
 * animal type, required skills, required equipment, availability and workload.
 */
public class TeamMatcher {

    public static final int BASE_SCORE = 50;
    public static final int POINTS_PER_FREE_SLOT = 10;
    public static final int SPECIALIST_BONUS = 10;

    /**
     * Finds the suitable teams, best match first.
     * Score = 50 + 10 per free slot + 10 if the team specialises in only this animal category.
     * Ties are broken by the lower workload, then by team ID.
     *
     * @param incident the incident that needs a team
     * @param teams    all registered teams
     * @return the suitable teams; an empty list means the incident must stay pending
     */
    public List<TeamMatch> findSuitableTeams(RescueIncident incident, Collection<RescueTeam> teams) {
        List<TeamMatch> matches = new ArrayList<>();
        for (RescueTeam team : teams) {
            if (getUnsuitableReason(incident, team) != null) {
                continue; // the team failed one of the filters
            }
            int score = BASE_SCORE + POINTS_PER_FREE_SLOT * team.getSpareCapacity();
            if (team.getCategories().size() == 1) {
                score += SPECIALIST_BONUS;
            }
            matches.add(new TeamMatch(team, score));
        }
        matches.sort(Comparator.comparingInt(TeamMatch::getMatchScore).reversed()
                .thenComparingInt(m -> m.getTeam().getWorkload())
                .thenComparing(m -> m.getTeam().getId()));
        return matches;
    }

    /**
     * Applies the matching filters in order: a) animal type, b) skills, c) equipment,
     * d) availability, e) workload.
     *
     * @param incident the incident
     * @param team     the team to check
     * @return null if the team is suitable, otherwise the first reason it is not
     */
    public String getUnsuitableReason(RescueIncident incident, RescueTeam team) {
        if (!team.canHandle(incident.getAnimal().getCategory())) {
            return "does not handle " + incident.getAnimal().getCategory().getLabel() + "s";
        }
        Set<RescueSkill> missingSkills = EnumSet.noneOf(RescueSkill.class);
        for (RescueSkill skill : incident.getRequiredSkills()) {
            if (!team.hasSkill(skill)) {
                missingSkills.add(skill);
            }
        }
        if (!missingSkills.isEmpty()) {
            return "missing skill(s): " + EnumText.labels(missingSkills);
        }
        Set<EquipmentType> missingEquipment = team.getMissingEquipment(incident.getSpecialRequirements());
        if (!missingEquipment.isEmpty()) {
            return "missing equipment: " + EnumText.labels(missingEquipment);
        }
        if (team.getStatus() == TeamStatus.UNAVAILABLE) {
            return "team is unavailable";
        }
        if (!team.hasCapacity()) {
            return "at maximum workload (" + team.getWorkload() + "/" + team.getMaxIncidents() + ")";
        }
        return null;
    }

    /**
     * Checks that a team chosen by the coordinator can take the incident.
     *
     * @param incident the incident
     * @param team     the chosen team
     * @throws TeamUnavailableException  if the team is unavailable or already full
     * @throws MissingEquipmentException if the team lacks required equipment
     * @throws InvalidTeamException      if the team cannot handle the animal or lacks a required skill
     */
    public void checkAssignable(RescueIncident incident, RescueTeam team)
            throws TeamUnavailableException, MissingEquipmentException, InvalidTeamException {
        if (team.getStatus() == TeamStatus.UNAVAILABLE) {
            throw new TeamUnavailableException("Team " + team.getId() + " is unavailable.");
        }
        if (!team.hasCapacity()) {
            throw new TeamUnavailableException("Team " + team.getId() + " is already handling its maximum of "
                    + team.getMaxIncidents() + " incident(s).");
        }
        Set<EquipmentType> missing = team.getMissingEquipment(incident.getSpecialRequirements());
        if (!missing.isEmpty()) {
            throw new MissingEquipmentException(team.getId(), missing);
        }
        if (!team.canHandle(incident.getAnimal().getCategory())) {
            throw new InvalidTeamException("Team " + team.getId() + " does not handle "
                    + incident.getAnimal().getCategory().getLabel() + "s.");
        }
        for (RescueSkill skill : incident.getRequiredSkills()) {
            if (!team.hasSkill(skill)) {
                throw new InvalidTeamException("Team " + team.getId() + " lacks the required skill: "
                        + skill.getLabel() + ".");
            }
        }
    }
}
