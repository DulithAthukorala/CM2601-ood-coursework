/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * File integrity tests for FileManager (brief Feature 5 and 6f/6g).
 */
package rescue.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import rescue.TestData;
import rescue.exception.DataFileException;
import rescue.model.IncidentStatus;
import rescue.model.RescueIncident;
import rescue.model.TeamStatus;
import rescue.service.IncidentManager;
import rescue.service.TeamRegistry;

class FileManagerTest {

    private static final String TEAM_ROW = "T01,Bird Team,AVAILABLE,2,BIRD,AVIAN_HANDLING;FIRST_AID,NET:2,"
            + "Ann Lee|07700 900001|Leader";
    private static final String INCIDENT_ROW = "INC-0001,BIRD,Gull,INJURED,\"Union St, roof\",PARK,1,NO,,"
            + "Bob,07700 900002,,2026-12-01T10:00,ASSIGNED,47,MEDIUM,T01";

    @TempDir
    Path dir;

    private FileManager files;
    private TeamRegistry registry;
    private IncidentManager manager;

    @BeforeEach
    void setUp() {
        this.files = new FileManager(this.dir);
        this.registry = new TeamRegistry();
        this.manager = new IncidentManager(this.registry);
    }

    private void write(String name, String... lines) throws Exception {
        Files.write(this.dir.resolve(name), List.of(lines), StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("FT-03 Teams and incidents load and the saved assignment restores the team workload")
    void loadValidData() throws Exception {
        write(FileManager.TEAMS_FILE, FileManager.TEAMS_HEADER, TEAM_ROW);
        write(FileManager.INCIDENTS_FILE, FileManager.INCIDENTS_HEADER, INCIDENT_ROW);
        assertEquals(1, this.files.loadTeams(this.registry).getLoadedCount());
        LoadResult<RescueIncident> result = this.files.loadIncidents(this.manager);
        assertEquals(1, result.getLoadedCount());
        assertEquals(0, result.getRejectedCount());
        assertEquals(1, this.registry.getTeam("T01").getWorkload());
        assertEquals("Union St, roof", this.manager.getIncident("INC-0001").getLocation().getDescription());
    }

    @Test
    @DisplayName("FT-04 Save then reload produces byte-identical files")
    void saveReloadRoundTrip() throws Exception {
        write(FileManager.TEAMS_FILE, FileManager.TEAMS_HEADER, TEAM_ROW);
        write(FileManager.INCIDENTS_FILE, FileManager.INCIDENTS_HEADER, INCIDENT_ROW);
        this.files.loadTeams(this.registry);
        this.files.loadIncidents(this.manager);
        this.files.saveTeams(this.registry.getAllTeams());
        this.files.saveIncidents(this.manager.getAllIncidents());
        byte[] teamsBefore = Files.readAllBytes(this.dir.resolve(FileManager.TEAMS_FILE));
        byte[] incidentsBefore = Files.readAllBytes(this.dir.resolve(FileManager.INCIDENTS_FILE));

        TeamRegistry registry2 = new TeamRegistry();
        IncidentManager manager2 = new IncidentManager(registry2);
        this.files.loadTeams(registry2);
        this.files.loadIncidents(manager2);
        this.files.saveTeams(registry2.getAllTeams());
        this.files.saveIncidents(manager2.getAllIncidents());
        assertEquals(new String(teamsBefore, StandardCharsets.UTF_8),
                Files.readString(this.dir.resolve(FileManager.TEAMS_FILE)));
        assertEquals(new String(incidentsBefore, StandardCharsets.UTF_8),
                Files.readString(this.dir.resolve(FileManager.INCIDENTS_FILE)));
        assertFalse(Files.exists(this.dir.resolve(FileManager.INCIDENTS_FILE + ".tmp")));
    }

    @Test
    @DisplayName("FT-05 Invalid CSV rows are skipped and reported with their line numbers (brief 6f)")
    void invalidRowsRejected() throws Exception {
        write(FileManager.TEAMS_FILE, FileManager.TEAMS_HEADER, TEAM_ROW,
                "T02,Broken,AVAILABLE,two,BIRD,,,X|07700 900003|Y");
        write(FileManager.INCIDENTS_FILE, FileManager.INCIDENTS_HEADER, INCIDENT_ROW,
                INCIDENT_ROW,
                "INC-0002,FISH,Carp,INJURED,Pond,PARK,1,NO,,Bob,07700 900002,,2026-12-01T10:00,PENDING_ASSIGNMENT,47,MEDIUM,",
                "INC-0003,BIRD,Gull,INJURED,Pond,PARK,1,NO,,Bob,07700 900002,,2026-12-01T10:00,PENDING_ASSIGNMENT,47,CRITICAL,",
                "too,few,columns");
        LoadResult<?> teams = this.files.loadTeams(this.registry);
        assertEquals(1, teams.getRejectedCount());
        assertTrue(teams.getErrors().get(0).startsWith("teams.csv line 3:"));
        LoadResult<RescueIncident> incidents = this.files.loadIncidents(this.manager);
        assertEquals(1, incidents.getLoadedCount());
        assertEquals(4, incidents.getRejectedCount());
        List<String> errors = incidents.getErrors();
        assertTrue(errors.get(0).startsWith("incidents.csv line 3:") && errors.get(0).contains("already exists"));
        assertTrue(errors.get(1).startsWith("incidents.csv line 4:") && errors.get(1).contains("FISH"));
        assertTrue(errors.get(2).contains("does not match score"));
        assertTrue(errors.get(3).contains("expected 17 columns"));
    }

    @Test
    @DisplayName("FT-06 A missing data file throws DataFileException (brief 6g)")
    void missingFile() {
        assertThrows(DataFileException.class, () -> this.files.loadTeams(this.registry));
    }

    @Test
    @DisplayName("FT-07 A failed save throws DataFileException and leaves no temporary file (brief 6g)")
    void failedWrite() throws Exception {
        Path blocker = this.dir.resolve("not-a-folder");
        Files.writeString(blocker, "this is a file, not a folder");
        FileManager broken = new FileManager(blocker);
        assertThrows(DataFileException.class, () -> broken.saveIncidents(this.manager.getAllIncidents()));
        assertThrows(DataFileException.class, () -> broken.writeRescueReport(this.manager.getAllIncidents()));
        assertEquals(1, Files.list(this.dir).count());
    }

    @Test
    @DisplayName("FT-08 Rescue report lists pending and completed incidents and is written to reports/")
    void rescueReport() throws Exception {
        this.registry.registerTeam(TestData.birdTeam("T01", 2));
        RescueIncident done = TestData.simpleBird("INC-0001");
        RescueIncident waiting = TestData.simpleBird("INC-0002");
        this.manager.addIncident(done);
        this.manager.addIncident(waiting);
        this.manager.assignTeam("INC-0001", "T01", null);
        this.manager.updateStatus("INC-0001", IncidentStatus.IN_PROGRESS, "T01");
        this.manager.updateStatus("INC-0001", IncidentStatus.COMPLETED, "T01");
        Path report = this.files.writeRescueReport(this.manager.getAllIncidents());
        String text = Files.readString(report);
        assertTrue(text.contains("Pending: 1") && text.contains("Completed: 1"));
        assertTrue(text.indexOf("INC-0002") < text.indexOf("COMPLETED (most recent first)"));
        assertTrue(text.indexOf("INC-0001") > text.indexOf("COMPLETED (most recent first)"));
        assertEquals(TeamStatus.AVAILABLE, this.registry.getTeam("T01").getStatus());
    }

    @Test
    @DisplayName("FT-09 Activity log records assignments and status changes with one header row")
    void activityLog() throws Exception {
        RescueIncident incident = TestData.simpleBird("INC-0001");
        this.files.appendActivityLog(incident, "REPORTED", "Tester");
        this.files.appendActivityLog(incident, "STATUS_CHANGED", "Tester");
        List<String> lines = Files.readAllLines(this.dir.resolve(FileManager.ACTIVITY_LOG_FILE));
        assertEquals(3, lines.size());
        assertEquals(FileManager.ACTIVITY_HEADER, lines.get(0));
        assertTrue(lines.get(2).contains("INC-0001,STATUS_CHANGED,PENDING_ASSIGNMENT"));
    }
}
