/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Prints incidents, teams and results as formatted console tables.
 */
package rescue.ui;

import java.io.PrintStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

import rescue.concurrency.BatchResult;
import rescue.model.Equipment;
import rescue.model.EnumText;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;
import rescue.model.person.TeamMember;
import rescue.service.TeamMatch;

/**
 * Formats output for the end user with fixed-width columns (String.format).
 */
public class TablePrinter {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int WIDTH = 104;

    private final PrintStream out;

    /**
     * @param out where to print (System.out in the application)
     */
    public TablePrinter(PrintStream out) {
        this.out = out;
    }

    /**
     * Prints a boxed screen title.
     */
    public void title(String text) {
        this.out.println();
        this.out.println("=".repeat(WIDTH));
        this.out.println("  " + text);
        this.out.println("=".repeat(WIDTH));
    }

    public void info(String text) {
        this.out.println("  " + text);
    }

    public void success(String text) {
        this.out.println("  [OK] " + text);
    }

    public void error(String text) {
        this.out.println("  [ERROR] " + text);
    }

    public void warning(String text) {
        this.out.println("  [WARNING] " + text);
    }

    /**
     * @return the text cut to the given width (ending in "..." if it was longer)
     */
    private static String fit(String text, int width) {
        if (text == null) {
            return "";
        }
        return text.length() <= width ? text : text.substring(0, width - 3) + "...";
    }

    // ------------------------------------------------------------------ incidents

    /**
     * Prints incidents as a table (one row each).
     *
     * @param incidents the incidents, already in the wanted order
     */
    public void printIncidents(List<RescueIncident> incidents) {
        if (incidents.isEmpty()) {
            info("No incidents to show.");
            return;
        }
        String format = "  %-9s %-8s %5s  %-20s %-10s %-24s %-6s %-18s %-4s%n";
        this.out.printf(format, "ID", "Priority", "Score", "Animal", "Condition", "Location", "Danger",
                "Status", "Team");
        this.out.println("  " + "-".repeat(WIDTH - 2));
        for (RescueIncident i : incidents) {
            this.out.printf(format, i.getId(), i.getPriorityLevel().getLabel(), i.getPriorityScore(),
                    fit(i.getAnimal().toString(), 20), i.getCondition().getLabel(),
                    fit(i.getLocation().getDescription(), 24), i.isImmediateDanger() ? "YES" : "no",
                    i.getStatus().getLabel(), i.getAssignedTeam() == null ? "-" : i.getAssignedTeam().getId());
        }
        info(incidents.size() + " incident(s).");
    }

    /**
     * Prints every detail of one incident.
     *
     * @param i the incident
     */
    public void printIncidentDetails(RescueIncident i) {
        String format = "  %-22s %s%n";
        this.out.println("  " + "-".repeat(WIDTH - 2));
        this.out.printf(format, "Incident ID:", i.getId());
        this.out.printf(format, "Status:", i.getStatus().getLabel());
        this.out.printf(format, "Priority:", i.getPriorityLevel().getLabel() + " (score " + i.getPriorityScore()
                + " of 100)");
        this.out.printf(format, "Animal:", i.getAnimal() + " x" + i.getNumberOfAnimals());
        this.out.printf(format, "Condition:", i.getCondition().getLabel());
        this.out.printf(format, "Immediate danger:", i.isImmediateDanger() ? "YES" : "No");
        this.out.printf(format, "Location:", i.getLocation());
        this.out.printf(format, "Special requirements:", i.getSpecialRequirements().isEmpty() ? "none"
                : labels(i.getSpecialRequirements()));
        this.out.printf(format, "Required skills:", labels(i.getRequiredSkills()));
        this.out.printf(format, "Handling advice:", i.getAnimal().getHandlingAdvice());
        this.out.printf(format, "Reported by:", i.getReporter().getName() + ", " + i.getReporter().getContactDetails());
        this.out.printf(format, "Reported at:", i.getReportedAt().format(TIME));
        this.out.printf(format, "Assigned team:", i.getAssignedTeam() == null ? "none"
                : i.getAssignedTeam().getId() + " " + i.getAssignedTeam().getName());
        this.out.println("  " + "-".repeat(WIDTH - 2));
    }

    /**
     * @return enum constants as readable labels, e.g. "Net, Ladder"
     */
    public static String labels(Iterable<? extends Enum<?>> values) {
        return EnumText.labels(values);
    }

    // ------------------------------------------------------------------ teams

    /**
     * Prints teams with their status, workload, categories, skills and equipment.
     *
     * @param teams the teams
     */
    public void printTeams(List<RescueTeam> teams) {
        if (teams.isEmpty()) {
            info("No teams registered.");
            return;
        }
        String format = "  %-4s %-26s %-12s %-5s %-24s %s%n";
        this.out.printf(format, "ID", "Name", "Status", "Load", "Animals", "Skills");
        this.out.println("  " + "-".repeat(WIDTH - 2));
        for (RescueTeam t : teams) {
            this.out.printf(format, t.getId(), fit(t.getName(), 26), t.getStatus().getLabel(),
                    t.getWorkload() + "/" + t.getMaxIncidents(), fit(labels(t.getCategories()), 24),
                    labels(t.getSkills()));
            StringBuilder equipment = new StringBuilder();
            for (Equipment item : t.getEquipment()) {
                if (equipment.length() > 0) {
                    equipment.append(", ");
                }
                equipment.append(item);
            }
            this.out.printf("  %-4s Equipment: %s%n", "", equipment.length() == 0 ? "none" : equipment);
            this.out.printf("  %-4s Members:   %d (%s)%n", "", t.getMembers().size(), memberNames(t));
        }
        info(teams.size() + " team(s).");
    }

    private static String memberNames(RescueTeam team) {
        StringBuilder sb = new StringBuilder();
        for (TeamMember member : team.getMembers()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(member.getName()).append(" - ").append(member.getRole());
        }
        return fit(sb.toString(), 80);
    }

    /**
     * Prints the suitable teams for an incident, best first.
     *
     * @param matches the matches
     */
    public void printMatches(List<TeamMatch> matches) {
        String format = "  %-4s %-4s %-26s %-6s %-5s %s%n";
        this.out.printf(format, "Rank", "ID", "Name", "Match", "Load", "Animals");
        this.out.println("  " + "-".repeat(70));
        int rank = 1;
        for (TeamMatch m : matches) {
            RescueTeam t = m.getTeam();
            this.out.printf(format, rank++, t.getId(), fit(t.getName(), 26), m.getMatchScore(),
                    t.getWorkload() + "/" + t.getMaxIncidents(), labels(t.getCategories()));
        }
    }

    /**
     * Prints the outcome of a concurrent batch.
     *
     * @param result the batch result
     */
    public void printBatchResult(BatchResult result) {
        this.out.println();
        info(result.getTitle() + " - finished in " + result.getElapsedMillis() + " ms");
        info("Worker threads used: " + result.getThreadNames());
        for (String line : result.getSucceeded()) {
            success(line);
        }
        for (String line : result.getFailed()) {
            this.out.println("  [FAILED] " + line);
        }
        info(result.getSucceeded().size() + " succeeded, " + result.getFailed().size() + " failed.");
    }
}
