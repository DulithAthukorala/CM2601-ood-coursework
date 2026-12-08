/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Shared test fixtures: ready-made teams, reporters and incidents.
 */
package rescue;

import java.util.EnumSet;
import java.util.Set;

import rescue.model.AnimalCategory;
import rescue.model.AnimalCondition;
import rescue.model.EnvironmentType;
import rescue.model.Equipment;
import rescue.model.EquipmentType;
import rescue.model.Location;
import rescue.model.RescueIncident;
import rescue.model.RescueSkill;
import rescue.model.RescueTeam;
import rescue.model.person.Reporter;

/**
 * Builders used by several test classes so each test only states what matters to it.
 */
public final class TestData {

    private TestData() {
    }

    public static Reporter reporter() {
        return new Reporter("Test Reporter", "07700 900000", "reporter@example.com");
    }

    /**
     * A bird team with avian handling, first aid and rope access, carrying a net and a ladder.
     */
    public static RescueTeam birdTeam(String id, int max) throws Exception {
        RescueTeam team = new RescueTeam(id, "Bird Team " + id, max);
        team.addMember("Leader " + id, "07700 900001", "Team Leader");
        team.addCategory(AnimalCategory.BIRD);
        team.addSkill(RescueSkill.AVIAN_HANDLING);
        team.addSkill(RescueSkill.FIRST_AID);
        team.addSkill(RescueSkill.ROPE_ACCESS);
        team.addEquipment(new Equipment(EquipmentType.NET, 2));
        team.addEquipment(new Equipment(EquipmentType.LADDER));
        return team;
    }

    /**
     * An incident with the given details and no special requirements.
     */
    public static RescueIncident incident(String id, AnimalCategory category, AnimalCondition condition,
                                          EnvironmentType environment, int count, boolean danger) throws Exception {
        return incident(id, category, condition, environment, count, danger, EnumSet.noneOf(EquipmentType.class));
    }

    public static RescueIncident incident(String id, AnimalCategory category, AnimalCondition condition,
                                          EnvironmentType environment, int count, boolean danger,
                                          Set<EquipmentType> needs) throws Exception {
        return new RescueIncident(id, category, "Test species", condition,
                new Location("Test location", environment), count, danger, needs, reporter());
    }

    /**
     * A pending injured bird in a park (needs avian handling and first aid).
     */
    public static RescueIncident simpleBird(String id) throws Exception {
        return incident(id, AnimalCategory.BIRD, AnimalCondition.INJURED, EnvironmentType.PARK, 1, false);
    }
}
