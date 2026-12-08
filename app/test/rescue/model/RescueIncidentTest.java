/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Unit tests for RescueIncident: validation, associations and life-cycle.
 */
package rescue.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import rescue.TestData;
import rescue.exception.InvalidPriorityException;
import rescue.exception.InvalidStatusTransitionException;
import rescue.exception.MissingLocationException;

class RescueIncidentTest {

    @Test
    @DisplayName("UT-20 Missing location throws MissingLocationException (brief 6c)")
    void missingLocation() {
        assertThrows(MissingLocationException.class, () -> new Location("  ", EnvironmentType.PARK));
        assertThrows(MissingLocationException.class, () -> new RescueIncident("INC-0001", AnimalCategory.BIRD,
                "Gull", AnimalCondition.INJURED, null, 1, false, null, TestData.reporter()));
    }

    @Test
    @DisplayName("UT-21 Zero animals or missing condition throws InvalidPriorityException (brief 6b)")
    void invalidPriorityData() {
        assertThrows(InvalidPriorityException.class, () -> TestData.incident("INC-0001", AnimalCategory.BIRD,
                AnimalCondition.INJURED, EnvironmentType.PARK, 0, false));
        assertThrows(InvalidPriorityException.class, () -> TestData.incident("INC-0001", AnimalCategory.BIRD,
                null, EnvironmentType.PARK, 1, false));
        assertThrows(InvalidPriorityException.class, () -> TestData.simpleBird("INC-0001").setPriority(101,
                PriorityLevel.CRITICAL));
    }

    @Test
    @DisplayName("UT-22 Required skills combine animal, environment and first aid for injured animals")
    void requiredSkills() throws Exception {
        RescueIncident incident = TestData.incident("INC-0001", AnimalCategory.MAMMAL, AnimalCondition.INJURED,
                EnvironmentType.ROOFTOP, 1, false);
        assertEquals(EnumSet.of(RescueSkill.MAMMAL_HANDLING, RescueSkill.ROPE_ACCESS, RescueSkill.FIRST_AID),
                incident.getRequiredSkills());
    }

    @Test
    @DisplayName("UT-23 Assigning a team updates both ends of the association")
    void assignTeamIsBidirectional() throws Exception {
        RescueTeam team = TestData.birdTeam("T01", 2);
        RescueIncident incident = TestData.simpleBird("INC-0001");
        incident.assignTeam(team);
        assertSame(team, incident.getAssignedTeam());
        assertTrue(team.getActiveIncidents().contains(incident));
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
    }

    @Test
    @DisplayName("UT-24 Completing an incident releases the team; illegal transitions are rejected")
    void lifeCycle() throws Exception {
        RescueTeam team = TestData.birdTeam("T01", 1);
        RescueIncident incident = TestData.simpleBird("INC-0001");
        assertThrows(InvalidStatusTransitionException.class, () -> incident.changeStatus(IncidentStatus.COMPLETED));
        incident.assignTeam(team);
        assertThrows(InvalidStatusTransitionException.class, () -> incident.assignTeam(team));
        incident.changeStatus(IncidentStatus.IN_PROGRESS);
        incident.changeStatus(IncidentStatus.COMPLETED);
        assertEquals(0, team.getWorkload());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
        assertThrows(InvalidStatusTransitionException.class, () -> incident.changeStatus(IncidentStatus.CANCELLED));
    }

    @Test
    @DisplayName("UT-25 Incidents sort by priority score, then by report time")
    void comparableOrdering() throws Exception {
        RescueIncident low = TestData.simpleBird("INC-0001");
        RescueIncident high = TestData.simpleBird("INC-0002");
        low.setPriority(30, PriorityLevel.LOW);
        high.setPriority(90, PriorityLevel.CRITICAL);
        List<RescueIncident> list = new ArrayList<>();
        list.add(low);
        list.add(high);
        Collections.sort(list);
        assertSame(high, list.get(0));
        assertNull(low.getAssignedTeam());
    }
}
