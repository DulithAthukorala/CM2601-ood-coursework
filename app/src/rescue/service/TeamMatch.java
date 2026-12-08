/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * A suitable team for an incident together with its match score.
 */
package rescue.service;

import rescue.model.RescueTeam;

/**
 * One result of a team search: a suitable team and how well it matches (higher is better).
 */
public class TeamMatch {

    private final RescueTeam team;
    private final int matchScore;

    /**
     * @param team       the suitable team
     * @param matchScore how well it matches
     */
    public TeamMatch(RescueTeam team, int matchScore) {
        this.team = team;
        this.matchScore = matchScore;
    }

    public RescueTeam getTeam() {
        return this.team;
    }

    public int getMatchScore() {
        return this.matchScore;
    }

    @Override
    public String toString() {
        return this.team.getId() + " " + this.team.getName() + " (match " + this.matchScore + ")";
    }
}
