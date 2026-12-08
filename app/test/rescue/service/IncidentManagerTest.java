/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Unit tests for the incident manager.
 */
package rescue.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import rescue.TestData;
import rescue.exception.DuplicateIncidentException;
import rescue.exception.IncidentNotFoundException;
import rescue.exception.InvalidStatusTransitionException;
import rescue.exception.InvalidTeamException;
import rescue.model.AnimalCategory;
import rescue.model.AnimalCondition;
import rescue.model.EnvironmentType;
import rescue.model.IncidentStatus;
import rescue.model.Location;
import rescue.model.PriorityLevel;
import rescue.model.RescueIncident;

class IncidentManagerTest {

    private TeamRegistry registry;
    private IncidentManager manager;

    @BeforeEach
    void setUp() throws Exception {
        this.registry = new TeamRegistry();
        this.registry.registerTeam(TestData.birdTeam("T01", 2));
        this.registry.registerTeam(TestData.birdTeam("T02", 2));
        this.manager = new IncidentManager(this.registry);
    }

    private RescueIncident report(AnimalCondition condition, EnvironmentType environment) throws Exception {
        return this.manager.reportIncident(AnimalCategory.BIRD, "Gull", condition,
                new Location("Somewhere", environment), TestData.reporter());
    }

    @Test
    @DisplayName("UT-39 Reporting generates sequential unique IDs and assesses the priority")
    void reportIncident() throws Exception {
        RescueIncident first = report(AnimalCondition.INJURED, EnvironmentType.PARK);
        RescueIncident second = report(AnimalCondition.DISPLACED, EnvironmentType.PARK);
        assertEquals("INC-0001", first.getId());
        assertEquals("INC-0002", second.getId());
        assertEquals(47, first.getPriorityScore()); // 40 + 0 + 0 + 2 + 5
        assertEquals(PriorityLevel.MEDIUM, first.getPriorityLevel());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, first.getStatus());
    }

    @Test
    @DisplayName("UT-40 Duplicate incident ID throws DuplicateIncidentException (brief 6e)")
    void duplicateIncident() throws Exception {
        this.manager.addIncident(TestData.simpleBird("INC-0007"));
        assertThrows(DuplicateIncidentException.class,
                () -> this.manager.addIncident(TestData.simpleBird("inc-0007")));
        assertEquals("INC-0008", this.manager.generateIncidentId()); // counter moved past loaded IDs
    }

    @Test
    @DisplayName("UT-41 Pending incidents come out of the priority queue most urgent first")
    void pendingByPriority() throws Exception {
        report(AnimalCondition.DISPLACED, EnvironmentType.PARK);
        RescueIncident urgent = report(AnimalCondition.INJURED, EnvironmentType.ROAD);
        report(AnimalCondition.TRAPPED, EnvironmentType.RESIDENTIAL);
        List<RescueIncident> pending = this.manager.getPendingByPriority();
        assertEquals(urgent, pending.get(0));
        assertTrue(pending.get(0).getPriorityScore() >= pending.get(1).getPriorityScore());
        assertTrue(pending.get(1).getPriorityScore() >= pending.get(2).getPriorityScore());
    }

    @Test
    @DisplayName("UT-42 Assign, start and complete an incident; the team is released at the end")
    void assignAndComplete() throws Exception {
        RescueIncident incident = report(AnimalCondition.INJURED, EnvironmentType.PARK);
        assertEquals(2, this.manager.findSuitableTeams(incident.getId()).size());
        this.manager.assignTeam(incident.getId(), "T01", null);
        assertThrows(InvalidStatusTransitionException.class,
                () -> this.manager.assignTeam(incident.getId(), "T02", null));
        this.manager.updateStatus(incident.getId(), IncidentStatus.IN_PROGRESS, "T01");
        this.manager.updateStatus(incident.getId(), IncidentStatus.COMPLETED, null);
        assertEquals(0, this.registry.getTeam("T01").getWorkload());
        assertEquals(1, this.manager.countByStatus().get(IncidentStatus.COMPLETED));
    }

    @Test
    @DisplayName("UT-43 A team cannot update an incident assigned to another team; unknown IDs are rejected")
    void wrongTeamAndUnknownIds() throws Exception {
        RescueIncident incident = report(AnimalCondition.INJURED, EnvironmentType.PARK);
        this.manager.assignTeam(incident.getId(), "T01", null);
        assertThrows(InvalidTeamException.class,
                () -> this.manager.updateStatus(incident.getId(), IncidentStatus.IN_PROGRESS, "T02"));
        assertThrows(IncidentNotFoundException.class, () -> this.manager.getIncident("INC-9999"));
        assertThrows(InvalidTeamException.class, () -> this.manager.assignTeam(incident.getId(), "T99", null));
    }

    @Test
    @DisplayName("UT-44 With no suitable team the incident stays Pending Assignment")
    void keepPending() throws Exception {
        RescueIncident reptile = this.manager.reportIncident(AnimalCategory.REPTILE, "Snake",
                AnimalCondition.TRAPPED, new Location("Pond", EnvironmentType.WATER), TestData.reporter());
        assertTrue(this.manager.findSuitableTeams(reptile.getId()).isEmpty());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, reptile.getStatus());
    }
}
