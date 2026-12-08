/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Menu for the rescue coordinator.
 */
package rescue.ui;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import rescue.concurrency.BatchResult;
import rescue.exception.DataFileException;
import rescue.exception.RescueSystemException;
import rescue.io.CsvRow;
import rescue.model.AnimalCategory;
import rescue.model.Equipment;
import rescue.model.EquipmentType;
import rescue.model.IncidentStatus;
import rescue.model.RescueIncident;
import rescue.model.RescueSkill;
import rescue.model.RescueTeam;
import rescue.model.person.RescueCoordinator;
import rescue.service.IncidentManager;
import rescue.service.TeamMatch;

/**
 * Rescue coordinator menu: View Incident, Assess Incident Priority, Register Rescue Team,
 * Search Available Teams, Assign Rescue Team (with Keep Incident Pending), Update Incident
 * Status and Generate Rescue Report, plus the concurrent batch operations.
 */
public class CoordinatorMenu extends Menu {

    private RescueCoordinator coordinator;

    public CoordinatorMenu(ConsoleUI ui) {
        super(ui);
    }

    /**
     * Identifies the coordinator once per session (name and staff ID are validated).
     */
    @Override
    protected boolean onEnter() {
        if (this.coordinator != null) {
            return true;
        }
        this.printer.title("RESCUE COORDINATOR - sign in");
        while (true) {
            String name = this.input.readNonBlank("Your name");
            String staffId = this.input.readNonBlank("Staff ID (e.g. S001)");
            try {
                this.coordinator = new RescueCoordinator(name, staffId);
                this.printer.success("Signed in as " + this.coordinator + ".");
                return true;
            } catch (IllegalArgumentException e) {
                InputHelper.showInvalid(e.getMessage());
            }
        }
    }

    @Override
    protected String getTitle() {
        IncidentManager m = this.ui.getManager();
        return "RESCUE COORDINATOR - " + this.coordinator + "   |   incidents: " + m.size() + " ("
                + m.getPendingByPriority().size() + " pending)   teams: " + m.getTeamRegistry().size();
    }

    @Override
    protected String[] getOptions() {
        return new String[] {
            "View incidents (highest priority first)",
            "View incident details",
            "Re-assess priorities of open incidents (concurrent)",
            "Register a rescue team",
            "View rescue teams",
            "Search available teams for an incident",
            "Assign a rescue team to an incident",
            "Auto-assign teams to all pending incidents (concurrent)",
            "Process incoming reports file (concurrent)",
            "Update incident status",
            "Generate rescue report (completed and pending)",
            "Reload data from CSV files"
        };
    }

    @Override
    protected void handleChoice(int choice) throws RescueSystemException {
        switch (choice) {
            case 1: viewIncidents(); break;
            case 2: viewIncidentDetails(); break;
            case 3: reassessPriorities(); break;
            case 4: registerTeam(); break;
            case 5: this.printer.printTeams(this.ui.getRegistry().getAllTeams()); break;
            case 6: searchTeams(); break;
            case 7: assignTeam(); break;
            case 8: autoAssign(); break;
            case 9: processIncomingReports(); break;
            case 10: updateStatus(); break;
            case 11: generateReport(); break;
            case 12: this.ui.loadData(); break;
            default: break;
        }
    }

    // ------------------------------------------------------------------ View Incident

    private void viewIncidents() {
        int filter = this.input.readInt("Show (1) all, (2) pending, (3) active or (4) closed incidents", 1, 4);
        List<RescueIncident> shown = new ArrayList<>();
        for (RescueIncident incident : this.ui.getManager().getAllByPriority()) {
            IncidentStatus s = incident.getStatus();
            if (filter == 1 || (filter == 2 && s == IncidentStatus.PENDING_ASSIGNMENT)
                    || (filter == 3 && s.isActive()) || (filter == 4 && s.isClosed())) {
                shown.add(incident);
            }
        }
        this.printer.printIncidents(shown);
    }

    private void viewIncidentDetails() throws RescueSystemException {
        String id = this.input.readNonBlank("Incident ID (e.g. INC-0007)");
        this.printer.printIncidentDetails(this.ui.getManager().getIncident(id));
    }

    // ------------------------------------------------------------------ Assess Incident Priority

    private void reassessPriorities() {
        List<RescueIncident> open = new ArrayList<>();
        for (RescueIncident incident : this.ui.getManager().getAllByPriority()) {
            if (!incident.getStatus().isClosed()) {
                open.add(incident);
            }
        }
        BatchResult result = this.ui.getProcessor().recalculatePriorities(open);
        this.printer.printBatchResult(result);
        this.ui.saveIncidents();
    }

    // ------------------------------------------------------------------ Register Rescue Team

    private void registerTeam() throws RescueSystemException {
        this.printer.info("Enter the new team's profile. Every value is checked as you type it.");
        String suggested = this.ui.getRegistry().suggestNextId();
        String id;
        while (true) {
            String text = this.input.readLine("Team ID (press Enter for " + suggested + ")");
            id = text.isEmpty() ? suggested : text.toUpperCase();
            if (!id.matches(RescueTeam.ID_PATTERN)) {
                InputHelper.showInvalid("Invalid team ID '" + text + "'. Use T followed by digits, e.g. T07.");
            } else if (this.ui.getRegistry().contains(id)) {
                InputHelper.showInvalid("Team " + id + " already exists.");
            } else {
                break;
            }
        }
        String name = this.input.readNonBlank("Team name");
        int max = this.input.readInt("Maximum simultaneous incidents", 1, 10);
        RescueTeam team = new RescueTeam(id, name, max); // the constructor validates the values again
        Set<AnimalCategory> categories = this.input.readEnumSet("Animal categories the team can handle",
                AnimalCategory.values(), true);
        for (AnimalCategory category : categories) {
            team.addCategory(category);
        }
        for (RescueSkill skill : this.input.readEnumSet("Rescue skills", RescueSkill.values(), false)) {
            team.addSkill(skill);
        }
        for (EquipmentType type : this.input.readEnumSet("Available equipment", EquipmentType.values(), false)) {
            int quantity = this.input.readInt("Quantity of " + type.getLabel(), 1, 50);
            team.addEquipment(new Equipment(type, quantity));
        }
        do {
            try {
                team.addMember(this.input.readNonBlank("Member name"), this.input.readPhone("Member phone", true),
                        this.input.readOptional("Member role, e.g. Team Leader"));
            } catch (IllegalArgumentException e) {
                InputHelper.showInvalid(e.getMessage());
            }
        } while (team.getMembers().isEmpty() || this.input.readYesNo("Add another member?"));

        this.ui.getRegistry().registerTeam(team); // validates the complete profile
        this.ui.saveTeams();
        this.printer.success("Team " + team.getId() + " registered with status Available.");
        List<RescueTeam> one = new ArrayList<>();
        one.add(team);
        this.printer.printTeams(one);
    }

    // ------------------------------------------------------------------ Search Available Teams

    private void searchTeams() throws RescueSystemException {
        String id = this.input.readNonBlank("Incident ID, or ALL to search for every pending incident (concurrent)");
        if (id.equalsIgnoreCase("ALL")) {
            this.printer.printBatchResult(this.ui.getProcessor().searchTeamsForPending());
            return;
        }
        RescueIncident incident = this.ui.getManager().getIncident(id);
        showMatches(incident, this.ui.getManager().findSuitableTeams(incident.getId()));
    }

    /**
     * Shows the suitable teams, or explains why every team is unsuitable.
     */
    private void showMatches(RescueIncident incident, List<TeamMatch> matches) {
        this.printer.info(incident.toString());
        this.printer.info("Needs skills: " + TablePrinter.labels(incident.getRequiredSkills())
                + "   Equipment: " + (incident.getSpecialRequirements().isEmpty() ? "none"
                : TablePrinter.labels(incident.getSpecialRequirements())));
        if (!matches.isEmpty()) {
            this.printer.printMatches(matches);
            return;
        }
        this.printer.warning("No suitable team is available. Reasons:");
        for (RescueTeam team : this.ui.getRegistry().getAllTeams()) {
            this.printer.info("  " + team.getId() + " " + team.getName() + ": "
                    + this.ui.getManager().getTeamMatcher().getUnsuitableReason(incident, team));
        }
    }

    // ------------------------------------------------------------------ Assign Rescue Team

    private void assignTeam() throws RescueSystemException {
        List<RescueIncident> pending = this.ui.getManager().getPendingByPriority();
        if (pending.isEmpty()) {
            this.printer.info("There are no incidents pending assignment.");
            return;
        }
        this.printer.info("Incidents pending assignment:");
        this.printer.printIncidents(pending);
        RescueIncident incident = this.ui.getManager().getIncident(this.input.readNonBlank("Incident ID"));
        List<TeamMatch> matches = this.ui.getManager().findSuitableTeams(incident.getId()); // <<include>> search
        showMatches(incident, matches);
        if (matches.isEmpty()) {
            // <<extend>> Keep Incident Pending
            this.ui.logActivity(incident, "KEPT_PENDING", this.coordinator.toString());
            this.printer.warning("Incident " + incident.getId() + " stays Pending Assignment.");
            return;
        }
        String best = matches.get(0).getTeam().getId();
        String teamId = this.input.readLine("Team ID to assign (press Enter for the best match " + best + ")");
        this.ui.getManager().assignTeam(incident.getId(), teamId.isEmpty() ? best : teamId, this.coordinator);
        this.ui.saveAll();
        this.ui.logActivity(incident, "ASSIGNED", this.coordinator.toString());
        this.printer.success("Team " + incident.getAssignedTeam().getId() + " assigned to " + incident.getId()
                + ". Team workload is now " + incident.getAssignedTeam().getWorkload() + "/"
                + incident.getAssignedTeam().getMaxIncidents() + ".");
    }

    private void autoAssign() {
        List<RescueIncident> pending = this.ui.getManager().getPendingByPriority();
        BatchResult result = this.ui.getProcessor().autoAssignPending(this.coordinator);
        this.printer.printBatchResult(result);
        this.ui.saveAll();
        for (RescueIncident incident : pending) {
            if (incident.getStatus() == IncidentStatus.ASSIGNED) {
                this.ui.logActivity(incident, "ASSIGNED", "Auto-assign by " + this.coordinator);
            }
        }
    }

    // ------------------------------------------------------------------ Report Incident (batch)

    private void processIncomingReports() throws DataFileException {
        Path defaultFile = this.ui.getFileManager().getIncomingReportsFile();
        String text = this.input.readLine("Reports file (press Enter for " + defaultFile + ")");
        Path file = text.isEmpty() ? defaultFile : Paths.get(text);
        List<CsvRow> rows = this.ui.getFileManager().readIncomingReports(file);
        this.printer.info(rows.size() + " report(s) found. Every report creates a new incident.");
        if (!this.input.readYesNo("Process them now using " + this.ui.getProcessor().getThreadCount()
                + " worker threads?")) {
            return;
        }
        this.printer.printBatchResult(this.ui.getProcessor().processIncomingReports(rows));
        this.ui.saveIncidents();
    }

    // ------------------------------------------------------------------ Update Incident Status

    private void updateStatus() throws RescueSystemException {
        RescueIncident incident = this.ui.getManager().getIncident(
                this.input.readNonBlank("Incident ID"));
        this.printer.info(incident.toString());
        IncidentStatus next = this.input.readEnum("New status", new IncidentStatus[] {
            IncidentStatus.IN_PROGRESS, IncidentStatus.COMPLETED, IncidentStatus.CANCELLED});
        this.ui.getManager().updateStatus(incident.getId(), next, null);
        this.ui.saveAll();
        this.ui.logActivity(incident, "STATUS_CHANGED", this.coordinator.toString());
        this.printer.success(incident.getId() + " is now " + next.getLabel() + ".");
        if (next.isClosed() && incident.getAssignedTeam() != null) {
            this.printer.info("Team " + incident.getAssignedTeam() + " has been released.");
        }
    }

    // ------------------------------------------------------------------ Generate Rescue Report

    private void generateReport() {
        List<RescueIncident> all = this.ui.getManager().getAllIncidents();
        String text = this.ui.getFileManager().buildReportText(all);
        try {
            Path file = this.ui.getFileManager().writeRescueReport(all);
            this.printer.success("Report saved to " + file.toAbsolutePath());
            if (this.input.readYesNo("Show the report here as well?")) {
                System.out.println(text);
            }
        } catch (DataFileException e) {
            this.printer.error(e.getMessage());
            this.printer.info("The report is shown below instead:");
            System.out.println(text);
        }
    }
}
