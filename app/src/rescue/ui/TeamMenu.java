/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Menu for a rescue team.
 */
package rescue.ui;

import java.util.List;

import rescue.exception.InvalidTeamException;
import rescue.exception.RescueSystemException;
import rescue.model.IncidentStatus;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;

/**
 * Rescue team menu: use cases "View Incident" and "Update Incident Status"
 * for the incidents assigned to the team.
 */
public class TeamMenu extends Menu {

    private RescueTeam team;

    public TeamMenu(ConsoleUI ui) {
        super(ui);
    }

    /**
     * Asks which team is using the menu. An unknown ID shows an error and returns to the main menu.
     */
    @Override
    protected boolean onEnter() {
        this.printer.title("RESCUE TEAM - sign in");
        this.printer.printTeams(this.ui.getRegistry().getAllTeams());
        try {
            this.team = this.ui.getRegistry().getTeam(this.input.readNonBlank("Your team ID (e.g. T01)"));
            return true;
        } catch (InvalidTeamException e) {
            this.printer.error(e.getMessage());
            return false;
        }
    }

    @Override
    protected String getTitle() {
        return "RESCUE TEAM - " + this.team;
    }

    @Override
    protected String[] getOptions() {
        return new String[] {
            "View our incidents",
            "View incident details",
            "Update incident status (start / complete)"
        };
    }

    @Override
    protected void handleChoice(int choice) throws RescueSystemException {
        switch (choice) {
            case 1:
                this.printer.printIncidents(this.ui.getManager().getIncidentsForTeam(this.team.getId()));
                break;
            case 2:
                this.printer.printIncidentDetails(readOwnIncident());
                break;
            case 3:
                updateStatus();
                break;
            default:
                break;
        }
    }

    /**
     * Reads an incident ID and checks the incident belongs to this team.
     *
     * @return the incident
     * @throws RescueSystemException if it does not exist or is not this team's incident
     */
    private RescueIncident readOwnIncident() throws RescueSystemException {
        RescueIncident incident = this.ui.getManager().getIncident(this.input.readNonBlank("Incident ID"));
        if (incident.getAssignedTeam() == null || !incident.getAssignedTeam().equals(this.team)) {
            throw new InvalidTeamException("Incident " + incident.getId() + " is not assigned to team "
                    + this.team.getId() + ".");
        }
        return incident;
    }

    private void updateStatus() throws RescueSystemException {
        List<RescueIncident> active = this.ui.getManager().getIncidentsForTeam(this.team.getId());
        active.removeIf(i -> !i.getStatus().isActive());
        if (active.isEmpty()) {
            this.printer.info("Your team has no active incidents.");
            return;
        }
        this.printer.printIncidents(active);
        RescueIncident incident = readOwnIncident();
        IncidentStatus next = this.input.readEnum("New status",
                new IncidentStatus[] {IncidentStatus.IN_PROGRESS, IncidentStatus.COMPLETED});
        this.ui.getManager().updateStatus(incident.getId(), next, this.team.getId());
        this.ui.saveAll();
        this.ui.logActivity(incident, "STATUS_CHANGED", "Team " + this.team.getId());
        this.printer.success(incident.getId() + " is now " + next.getLabel() + ". Team workload: "
                + this.team.getWorkload() + "/" + this.team.getMaxIncidents() + ".");
    }
}
