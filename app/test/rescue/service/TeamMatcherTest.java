/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Unit tests for team matching (brief Feature 4).
 */
package rescue.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import rescue.TestData;
import rescue.exception.InvalidTeamException;
import rescue.exception.MissingEquipmentException;
import rescue.exception.TeamUnavailableException;
import rescue.model.AnimalCategory;
import rescue.model.AnimalCondition;
import rescue.model.EnvironmentType;
import rescue.model.EquipmentType;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;
import rescue.model.TeamStatus;

class TeamMatcherTest {

    private final TeamMatcher matcher = new TeamMatcher();
    private RescueTeam specialist;
    private RescueTeam generalist;
    private List<RescueTeam> teams;

    @BeforeEach
    void setUp() throws Exception {
        this.specialist = TestData.birdTeam("T01", 2);
        this.generalist = TestData.birdTeam("T02", 3);
        this.generalist.addCategory(AnimalCategory.MAMMAL);
        this.teams = new ArrayList<>();
        this.teams.add(this.generalist);
        this.teams.add(this.specialist);
    }

    @Test
    @DisplayName("UT-31 Suitable teams are ranked by match score (spare capacity + specialist bonus)")
    void rankingOrder() throws Exception {
        List<TeamMatch> matches = this.matcher.findSuitableTeams(TestData.simpleBird("INC-0001"), this.teams);
        assertEquals(2, matches.size());
        assertEquals("T01", matches.get(0).getTeam().getId()); // 50 + 20 + 10 specialist = 80
        assertEquals(80, matches.get(0).getMatchScore());
        assertEquals(80, matches.get(1).getMatchScore());       // 50 + 30 spare = 80, tie -> lower workload, id
    }

    @Test
    @DisplayName("UT-32 Teams are filtered out for wrong animal type, missing skill or missing equipment")
    void filters() throws Exception {
        RescueIncident reptile = TestData.incident("INC-0001", AnimalCategory.REPTILE, AnimalCondition.TRAPPED,
                EnvironmentType.PARK, 1, false);
        assertTrue(this.matcher.findSuitableTeams(reptile, this.teams).isEmpty());
        RescueIncident onWater = TestData.incident("INC-0002", AnimalCategory.BIRD, AnimalCondition.TRAPPED,
                EnvironmentType.WATER, 1, false);
        assertTrue(this.matcher.getUnsuitableReason(onWater, this.specialist).contains("Water Rescue"));
        RescueIncident needsBoat = TestData.incident("INC-0003", AnimalCategory.BIRD, AnimalCondition.TRAPPED,
                EnvironmentType.PARK, 1, false, EnumSet.of(EquipmentType.BOAT));
        assertTrue(this.matcher.findSuitableTeams(needsBoat, this.teams).isEmpty());
    }

    @Test
    @DisplayName("UT-33 Unavailable or full teams are not suggested")
    void availabilityAndWorkload() throws Exception {
        this.generalist.setStatus(TeamStatus.UNAVAILABLE);
        this.specialist.addIncident(TestData.simpleBird("INC-0008"));
        this.specialist.addIncident(TestData.simpleBird("INC-0009"));
        RescueIncident incident = TestData.simpleBird("INC-0001");
        assertTrue(this.matcher.findSuitableTeams(incident, this.teams).isEmpty());
        assertNull(this.matcher.getUnsuitableReason(incident, TestData.birdTeam("T03", 1)));
    }

    @Test
    @DisplayName("UT-34 Assigning an unavailable or full team throws TeamUnavailableException (brief 6h)")
    void unavailableTeamRejected() throws Exception {
        RescueIncident incident = TestData.simpleBird("INC-0001");
        this.generalist.setStatus(TeamStatus.UNAVAILABLE);
        assertThrows(TeamUnavailableException.class, () -> this.matcher.checkAssignable(incident, this.generalist));
        RescueTeam full = TestData.birdTeam("T05", 1);
        full.addIncident(TestData.simpleBird("INC-0002"));
        assertThrows(TeamUnavailableException.class, () -> this.matcher.checkAssignable(incident, full));
    }

    @Test
    @DisplayName("UT-35 Assigning a team without required equipment throws MissingEquipmentException (brief 6i)")
    void missingEquipmentRejected() throws Exception {
        RescueIncident incident = TestData.incident("INC-0001", AnimalCategory.BIRD, AnimalCondition.TRAPPED,
                EnvironmentType.PARK, 1, false, EnumSet.of(EquipmentType.NET, EquipmentType.BOAT));
        MissingEquipmentException e = assertThrows(MissingEquipmentException.class,
                () -> this.matcher.checkAssignable(incident, this.specialist));
        assertEquals(EnumSet.of(EquipmentType.BOAT), e.getMissingEquipment());
    }

    @Test
    @DisplayName("UT-36 Assigning a team that cannot handle the animal throws InvalidTeamException")
    void wrongCategoryRejected() throws Exception {
        RescueIncident reptile = TestData.incident("INC-0001", AnimalCategory.REPTILE, AnimalCondition.TRAPPED,
                EnvironmentType.PARK, 1, false);
        assertThrows(InvalidTeamException.class, () -> this.matcher.checkAssignable(reptile, this.specialist));
    }
}
