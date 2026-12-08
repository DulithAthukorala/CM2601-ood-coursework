/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Unit tests for RescueTeam: validation, capabilities and workload.
 */
package rescue.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import rescue.TestData;
import rescue.exception.InvalidTeamException;

class RescueTeamTest {

    @Test
    @DisplayName("UT-14 Invalid team ID, blank name or capacity outside 1-10 throw InvalidTeamException (brief 6d)")
    void invalidTeamInformation() {
        assertThrows(InvalidTeamException.class, () -> new RescueTeam("Team1", "Name", 2));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam("T01", " ", 2));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam("T01", "Name", 0));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam("T01", "Name", 11));
    }

    @Test
    @DisplayName("UT-15 A team without members or animal categories fails validation")
    void incompleteProfileRejected() throws Exception {
        RescueTeam team = new RescueTeam("T01", "Name", 2);
        assertThrows(InvalidTeamException.class, team::validate);
        team.addMember("Ann", "07700 900000", "Leader");
        assertThrows(InvalidTeamException.class, team::validate);
        team.addCategory(AnimalCategory.BIRD);
        team.validate();
    }

    @Test
    @DisplayName("UT-16 Equipment of the same type is merged and missing equipment is reported")
    void equipmentAggregation() throws Exception {
        RescueTeam team = TestData.birdTeam("T01", 2);
        team.addEquipment(new Equipment(EquipmentType.NET, 3));
        assertEquals(5, team.getEquipment().get(0).getQuantity());
        assertEquals(EnumSet.of(EquipmentType.BOAT),
                team.getMissingEquipment(EnumSet.of(EquipmentType.NET, EquipmentType.BOAT)));
        Equipment removed = team.removeEquipment(EquipmentType.LADDER);
        assertEquals(EquipmentType.LADDER, removed.getType());
        assertFalse(team.hasEquipment(EquipmentType.LADDER));
    }

    @Test
    @DisplayName("UT-17 Team becomes Assigned at maximum workload and Available again when released")
    void workloadChangesStatus() throws Exception {
        RescueTeam team = TestData.birdTeam("T01", 1);
        RescueIncident incident = TestData.simpleBird("INC-0001");
        team.addIncident(incident);
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());
        assertFalse(team.isAvailableForWork());
        team.removeIncident(incident);
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
        assertTrue(team.hasCapacity());
    }

    @Test
    @DisplayName("UT-18 A team with active incidents cannot be made unavailable")
    void cannotBecomeUnavailableWhileBusy() throws Exception {
        RescueTeam team = TestData.birdTeam("T01", 2);
        team.addIncident(TestData.simpleBird("INC-0001"));
        assertThrows(InvalidTeamException.class, () -> team.setStatus(TeamStatus.UNAVAILABLE));
        assertThrows(InvalidTeamException.class, () -> team.setStatus(TeamStatus.ASSIGNED));
    }

    @Test
    @DisplayName("UT-19 Team CSV row lists categories, skills, equipment and members")
    void csvRow() throws Exception {
        String row = TestData.birdTeam("T01", 2).toCsvRow();
        assertEquals("T01,Bird Team T01,AVAILABLE,2,BIRD,AVIAN_HANDLING;ROPE_ACCESS;FIRST_AID,NET:2;LADDER:1,"
                + "Leader T01|07700 900001|Team Leader", row);
    }
}
