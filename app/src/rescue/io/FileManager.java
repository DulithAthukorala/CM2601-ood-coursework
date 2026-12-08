/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Loads and saves CSV data files and writes rescue reports.
 */
package rescue.io;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import rescue.exception.DataFileException;
import rescue.exception.InvalidCsvDataException;
import rescue.exception.RescueSystemException;
import rescue.model.AnimalCategory;
import rescue.model.AnimalCondition;
import rescue.model.Equipment;
import rescue.model.EquipmentType;
import rescue.model.EnvironmentType;
import rescue.model.IncidentStatus;
import rescue.model.Location;
import rescue.model.PriorityLevel;
import rescue.model.RescueIncident;
import rescue.model.RescueSkill;
import rescue.model.RescueTeam;
import rescue.model.TeamStatus;
import rescue.model.person.Reporter;
import rescue.service.IncidentManager;
import rescue.service.TeamRegistry;

/**
 * File handling (brief Feature 5). All files are UTF-8 CSV files with a header row.
 * <ul>
 *   <li>Reading uses BufferedReader inside try-with-resources, so files are always closed.</li>
 *   <li>Invalid rows are skipped and reported with their line number; valid rows still load.</li>
 *   <li>Saving writes a temporary file first and then moves it over the old file, so a failed
 *       write never leaves a half-written data file.</li>
 * </ul>
 */
public class FileManager {

    public static final String TEAMS_FILE = "teams.csv";
    public static final String INCIDENTS_FILE = "incidents.csv";
    public static final String ACTIVITY_LOG_FILE = "activity_log.csv";
    public static final String INCOMING_REPORTS_FILE = "incoming_reports.csv";
    public static final String REPORTS_FOLDER = "reports";

    public static final String TEAMS_HEADER =
            "teamId,name,status,maxIncidents,categories,skills,equipment,members";
    public static final String INCIDENTS_HEADER = "incidentId,animalType,species,condition,location,environment,"
            + "numberOfAnimals,immediateDanger,specialRequirements,reporterName,reporterPhone,reporterEmail,"
            + "reportedAt,status,priorityScore,priorityLevel,assignedTeamId";
    public static final String INCOMING_HEADER = "animalType,species,condition,location,environment,"
            + "numberOfAnimals,immediateDanger,specialRequirements,reporterName,reporterPhone,reporterEmail";
    public static final String ACTIVITY_HEADER = "timestamp,incidentId,action,status,teamId,performedBy";

    public static final int TEAM_COLUMNS = 8;
    public static final int INCIDENT_COLUMNS = 17;
    public static final int INCOMING_COLUMNS = 11;

    /** Unix line ending on every platform, so files are identical on Windows, macOS and Linux. */
    private static final String LINE_END = "\n";

    private static final Logger LOG = AppLogger.get(FileManager.class);
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Path dataDir;

    /**
     * @param dataDir folder that holds the data files (relative paths work from the application folder)
     */
    public FileManager(Path dataDir) {
        this.dataDir = dataDir;
    }

    public Path getDataDir() {
        return this.dataDir;
    }

    public Path getIncomingReportsFile() {
        return this.dataDir.resolve(INCOMING_REPORTS_FILE);
    }

    // ================================================================== reading

    /**
     * Reads every data line of a CSV file (the header and blank lines are skipped).
     *
     * @param file the file to read
     * @return the rows with their line numbers
     * @throws DataFileException if the file does not exist or cannot be read
     */
    public List<CsvRow> readRows(Path file) throws DataFileException {
        List<CsvRow> rows = new ArrayList<>();
        String fileName = file.getFileName().toString();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && line.startsWith("﻿")) {
                    line = line.substring(1); // ignore a byte-order mark added by Excel
                }
                if (lineNumber == 1 || line.trim().isEmpty()) {
                    continue; // header row or blank line
                }
                rows.add(new CsvRow(fileName, lineNumber, line));
            }
        } catch (NoSuchFileException e) {
            throw new DataFileException("File not found: " + file, e);
        } catch (IOException e) {
            throw new DataFileException("Could not read " + file + ": " + e.getMessage(), e);
        }
        return rows;
    }

    /**
     * Loads rescue teams from teams.csv into the registry (brief Feature 5b).
     *
     * @param registry the registry to fill
     * @return loaded teams and rejected rows
     * @throws DataFileException if the file cannot be read
     */
    public LoadResult<RescueTeam> loadTeams(TeamRegistry registry) throws DataFileException {
        LoadResult<RescueTeam> result = new LoadResult<>();
        for (CsvRow row : readRows(this.dataDir.resolve(TEAMS_FILE))) {
            try {
                RescueTeam team = parseTeam(row);
                try {
                    registry.registerTeam(team);
                } catch (RescueSystemException e) {
                    throw row.error(e.getMessage());
                }
                result.addItem(team);
            } catch (InvalidCsvDataException e) {
                result.addError(e.getMessage());
                LOG.warning("Rejected row: " + e.getMessage());
            }
        }
        LOG.info("Teams " + result);
        return result;
    }

    /**
     * Converts one row of teams.csv into a team.
     *
     * @param row the CSV row
     * @return the team
     * @throws InvalidCsvDataException if any field is invalid
     */
    private RescueTeam parseTeam(CsvRow row) throws InvalidCsvDataException {
        String[] f = row.getFields(TEAM_COLUMNS);
        try {
            RescueTeam team = new RescueTeam(f[0], f[1], parseInt(row, f[3], "maxIncidents"));
            for (String category : CsvUtil.splitList(f[4])) {
                team.addCategory(AnimalCategory.fromString(category));
            }
            for (String skill : CsvUtil.splitList(f[5])) {
                team.addSkill(RescueSkill.fromString(skill));
            }
            for (String item : CsvUtil.splitList(f[6])) {
                team.addEquipment(Equipment.parse(item));
            }
            for (String member : CsvUtil.splitList(f[7])) {
                String[] parts = member.split("\\|", -1);
                if (parts.length != 3) {
                    throw row.error("member '" + member + "' must be name|phone|role");
                }
                team.addMember(parts[0], parts[1], parts[2]);
            }
            // ASSIGNED is worked out again from the loaded incidents, so only UNAVAILABLE is restored here
            if (TeamStatus.fromString(f[2]) == TeamStatus.UNAVAILABLE) {
                team.setStatus(TeamStatus.UNAVAILABLE);
            }
            return team;
        } catch (RescueSystemException | IllegalArgumentException e) {
            if (e instanceof InvalidCsvDataException) {
                throw (InvalidCsvDataException) e;
            }
            throw new InvalidCsvDataException(row.getFileName(), row.getLineNumber(), e.getMessage(), e);
        }
    }

    /**
     * Loads incidents from incidents.csv and re-links them to their teams (brief Feature 5a).
     * Teams must be loaded first.
     *
     * @param manager the incident manager to fill (it also holds the team registry)
     * @return loaded incidents and rejected rows
     * @throws DataFileException if the file cannot be read
     */
    public LoadResult<RescueIncident> loadIncidents(IncidentManager manager) throws DataFileException {
        LoadResult<RescueIncident> result = new LoadResult<>();
        TeamRegistry registry = manager.getTeamRegistry();
        for (CsvRow row : readRows(this.dataDir.resolve(INCIDENTS_FILE))) {
            try {
                String[] f = row.getFields(INCIDENT_COLUMNS);
                RescueIncident incident = parseIncident(row, f);
                String teamId = f[16];
                RescueTeam team = null;
                if (!teamId.isEmpty()) {
                    if (!registry.contains(teamId)) {
                        throw row.error("assigned team " + teamId + " does not exist");
                    }
                    team = registry.getTeam(teamId);
                    if (incident.getStatus().isActive() && !team.hasCapacity()) {
                        throw row.error("team " + teamId + " would exceed its maximum workload");
                    }
                } else if (incident.getStatus().isActive()) {
                    throw row.error("status " + incident.getStatus() + " needs an assigned team");
                }
                if (team != null && incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                    throw row.error("a pending incident cannot have an assigned team");
                }
                manager.addIncident(incident); // may throw DuplicateIncidentException
                if (team != null) {
                    manager.restoreAssignment(incident, teamId);
                }
                result.addItem(incident);
            } catch (InvalidCsvDataException e) {
                result.addError(e.getMessage());
                LOG.warning("Rejected row: " + e.getMessage());
            } catch (RescueSystemException e) {
                String message = new InvalidCsvDataException(row.getFileName(), row.getLineNumber(),
                        e.getMessage()).getMessage();
                result.addError(message);
                LOG.warning("Rejected row: " + message);
            }
        }
        LOG.info("Incidents " + result);
        return result;
    }

    /**
     * Converts one row of incidents.csv into an incident.
     *
     * @param row the CSV row
     * @param f   its fields
     * @return the incident (not yet stored)
     * @throws InvalidCsvDataException if any field is invalid
     */
    private RescueIncident parseIncident(CsvRow row, String[] f) throws InvalidCsvDataException {
        try {
            Reporter reporter = new Reporter(f[9], f[10], f[11]);
            Location location = new Location(f[4], EnvironmentType.fromString(f[5]));
            LocalDateTime reportedAt = LocalDateTime.parse(f[12]);
            RescueIncident incident = new RescueIncident(f[0], AnimalCategory.fromString(f[1]), f[2],
                    AnimalCondition.fromString(f[3]), location, parseInt(row, f[6], "numberOfAnimals"),
                    parseYesNo(row, f[7]), parseEquipmentSet(f[8]), reporter, reportedAt,
                    IncidentStatus.fromString(f[13]));
            int score = parseInt(row, f[14], "priorityScore");
            PriorityLevel level = PriorityLevel.fromString(f[15]);
            if (score >= 0 && score <= 100 && PriorityLevel.fromScore(score) != level) {
                throw row.error("priority level " + level + " does not match score " + score);
            }
            incident.setPriority(score, level);
            return incident;
        } catch (DateTimeParseException e) {
            throw new InvalidCsvDataException(row.getFileName(), row.getLineNumber(),
                    "invalid date/time '" + f[12] + "'", e);
        } catch (RescueSystemException | IllegalArgumentException e) {
            if (e instanceof InvalidCsvDataException) {
                throw (InvalidCsvDataException) e;
            }
            throw new InvalidCsvDataException(row.getFileName(), row.getLineNumber(), e.getMessage(), e);
        }
    }

    /**
     * Reads a batch of incoming reports for concurrent processing (brief Feature 7a).
     *
     * @param file the incoming reports file
     * @return the data rows
     * @throws DataFileException if the file cannot be read
     */
    public List<CsvRow> readIncomingReports(Path file) throws DataFileException {
        return readRows(file);
    }

    // ================================================================== small parsing helpers

    /**
     * @param row    the row (for the error message)
     * @param text   the text to convert
     * @param column the column name
     * @return the whole number
     * @throws InvalidCsvDataException if the text is not a whole number
     */
    public static int parseInt(CsvRow row, String text, String column) throws InvalidCsvDataException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw row.error(column + " must be a whole number, found '" + text + "'");
        }
    }

    /**
     * @param row  the row (for the error message)
     * @param text YES/NO (also accepts Y/N, TRUE/FALSE)
     * @return true for yes
     * @throws InvalidCsvDataException if the text is not yes or no
     */
    public static boolean parseYesNo(CsvRow row, String text) throws InvalidCsvDataException {
        String value = text.trim().toUpperCase();
        if (value.equals("YES") || value.equals("Y") || value.equals("TRUE")) {
            return true;
        }
        if (value.equals("NO") || value.equals("N") || value.equals("FALSE")) {
            return false;
        }
        throw row.error("immediate danger must be YES or NO, found '" + text + "'");
    }

    /**
     * @param text equipment names separated by semicolons
     * @return the equipment types
     */
    public static Set<EquipmentType> parseEquipmentSet(String text) {
        Set<EquipmentType> set = EnumSet.noneOf(EquipmentType.class);
        for (String name : CsvUtil.splitList(text)) {
            set.add(EquipmentType.fromString(name));
        }
        return set;
    }

    // ================================================================== writing

    /**
     * Saves all teams (brief Feature 5d).
     *
     * @param teams the teams
     * @throws DataFileException if the file cannot be written
     */
    public void saveTeams(Collection<RescueTeam> teams) throws DataFileException {
        List<RescueTeam> sorted = new ArrayList<>(teams);
        sorted.sort(Comparator.comparing(RescueTeam::getId));
        List<String> lines = new ArrayList<>();
        for (RescueTeam team : sorted) {
            lines.add(team.toCsvRow()); // polymorphic call through CsvSerializable
        }
        writeAtomically(this.dataDir.resolve(TEAMS_FILE), TEAMS_HEADER, lines);
    }

    /**
     * Saves all incidents, including new ones and status changes (brief Feature 5c and 5d).
     *
     * @param incidents the incidents
     * @throws DataFileException if the file cannot be written
     */
    public void saveIncidents(Collection<RescueIncident> incidents) throws DataFileException {
        List<RescueIncident> sorted = new ArrayList<>(incidents);
        sorted.sort(Comparator.comparing(RescueIncident::getId));
        List<String> lines = new ArrayList<>();
        for (RescueIncident incident : sorted) {
            lines.add(incident.toCsvRow());
        }
        writeAtomically(this.dataDir.resolve(INCIDENTS_FILE), INCIDENTS_HEADER, lines);
    }

    /**
     * Writes a file safely: first to a temporary file, then moves it over the target.
     *
     * @param target the file to write
     * @param header the header row
     * @param lines  the data rows
     * @throws DataFileException if writing fails (the old file is left unchanged)
     */
    private void writeAtomically(Path target, String header, List<String> lines) throws DataFileException {
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        boolean moved = false;
        try {
            Files.createDirectories(target.toAbsolutePath().getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(header);
                writer.write(LINE_END);
                for (String line : lines) {
                    writer.write(line);
                    writer.write(LINE_END);
                }
            }
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            moved = true;
            LOG.info("Saved " + lines.size() + " rows to " + target.getFileName());
        } catch (IOException e) {
            throw new DataFileException("Could not save " + target + ": " + e.getMessage(), e);
        } finally {
            if (!moved) {
                try {
                    Files.deleteIfExists(temp); // clean up after a failed write
                } catch (IOException ignored) {
                    // nothing more can be done
                }
            }
        }
    }

    /**
     * Appends one line to the activity log of assignments and status changes (brief Feature 5d).
     *
     * @param incident    the incident that changed
     * @param action      what happened, e.g. "ASSIGNED" or "STATUS_CHANGE"
     * @param performedBy who did it
     * @throws DataFileException if the log cannot be written
     */
    public void appendActivityLog(RescueIncident incident, String action, String performedBy)
            throws DataFileException {
        Path file = this.dataDir.resolve(ACTIVITY_LOG_FILE);
        boolean newFile = !Files.exists(file);
        String teamId = incident.getAssignedTeam() == null ? "" : incident.getAssignedTeam().getId();
        String line = CsvUtil.join(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString(),
                incident.getId(), action, incident.getStatus().name(), teamId, performedBy);
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            if (newFile) {
                writer.write(ACTIVITY_HEADER);
                writer.write(LINE_END);
            }
            writer.write(line);
            writer.write(LINE_END);
        } catch (IOException e) {
            throw new DataFileException("Could not write the activity log: " + e.getMessage(), e);
        }
    }

    // ================================================================== rescue report (Feature 5e)

    /**
     * Builds the text of the rescue report: totals, pending incidents (most urgent first),
     * active incidents and completed incidents.
     *
     * @param incidents all incidents
     * @return the report text
     */
    public String buildReportText(List<RescueIncident> incidents) {
        List<RescueIncident> pending = new ArrayList<>();
        List<RescueIncident> active = new ArrayList<>();
        List<RescueIncident> completed = new ArrayList<>();
        int cancelled = 0;
        for (RescueIncident incident : incidents) {
            IncidentStatus status = incident.getStatus();
            if (status == IncidentStatus.PENDING_ASSIGNMENT) {
                pending.add(incident);
            } else if (status.isActive()) {
                active.add(incident);
            } else if (status == IncidentStatus.COMPLETED) {
                completed.add(incident);
            } else {
                cancelled++;
            }
        }
        Collections.sort(pending);
        Collections.sort(active);
        completed.sort(Comparator.comparing(RescueIncident::getReportedAt).reversed());

        String rule = "=".repeat(98);
        StringBuilder sb = new StringBuilder();
        sb.append(rule).append('\n');
        sb.append("URBAN WILDLIFE RESCUE - RESCUE INCIDENT REPORT\n");
        sb.append("Generated: ").append(LocalDateTime.now().format(DISPLAY_TIME)).append('\n');
        sb.append(rule).append('\n');
        sb.append(String.format("Total incidents: %d   Pending: %d   Active: %d   Completed: %d   Cancelled: %d%n",
                incidents.size(), pending.size(), active.size(), completed.size(), cancelled));
        sb.append("By priority:    ");
        Map<PriorityLevel, Integer> byPriority = new java.util.EnumMap<>(PriorityLevel.class);
        for (PriorityLevel level : PriorityLevel.values()) {
            byPriority.put(level, 0);
        }
        for (RescueIncident incident : incidents) {
            byPriority.put(incident.getPriorityLevel(), byPriority.get(incident.getPriorityLevel()) + 1);
        }
        for (PriorityLevel level : PriorityLevel.values()) {
            sb.append(level.getLabel()).append(": ").append(byPriority.get(level)).append("   ");
        }
        sb.append('\n');
        appendSection(sb, "PENDING ASSIGNMENT (most urgent first)", pending);
        appendSection(sb, "ACTIVE (assigned / in progress)", active);
        appendSection(sb, "COMPLETED (most recent first)", completed);
        sb.append(rule).append('\n');
        return sb.toString();
    }

    /**
     * Adds one table of incidents to the report.
     */
    private void appendSection(StringBuilder sb, String title, List<RescueIncident> list) {
        sb.append('\n').append(title).append(" - ").append(list.size()).append(" incident(s)\n");
        if (list.isEmpty()) {
            sb.append("  (none)\n");
            return;
        }
        String format = "%-9s %-8s %-5s %-22s %-10s %-26s %-5s %-16s%n";
        sb.append(String.format(format, "ID", "Priority", "Score", "Animal", "Condition", "Location", "Team",
                "Reported"));
        sb.append("-".repeat(98)).append('\n');
        for (RescueIncident i : list) {
            sb.append(String.format(format, i.getId(), i.getPriorityLevel().getLabel(), i.getPriorityScore(),
                    shorten(i.getAnimal().toString(), 22), i.getCondition().getLabel(),
                    shorten(i.getLocation().getDescription(), 26),
                    i.getAssignedTeam() == null ? "-" : i.getAssignedTeam().getId(),
                    i.getReportedAt().format(DISPLAY_TIME)));
        }
    }

    /**
     * @return the text cut to the given width (with "..." if it was longer)
     */
    private static String shorten(String text, int width) {
        return text.length() <= width ? text : text.substring(0, width - 3) + "...";
    }

    /**
     * Writes the rescue report to data/reports/rescue_report_yyyyMMdd_HHmmss.txt.
     *
     * @param incidents all incidents
     * @return the path of the report file
     * @throws DataFileException if the report cannot be written
     */
    public Path writeRescueReport(List<RescueIncident> incidents) throws DataFileException {
        Path folder = this.dataDir.resolve(REPORTS_FOLDER);
        Path file = folder.resolve("rescue_report_" + LocalDateTime.now().format(FILE_STAMP) + ".txt");
        try {
            Files.createDirectories(folder);
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                writer.write(buildReportText(incidents));
            }
        } catch (IOException e) {
            throw new DataFileException("Could not write the rescue report: " + e.getMessage(), e);
        }
        LOG.info("Rescue report written to " + file);
        return file;
    }
}
