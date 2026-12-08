/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Unit tests for the team registry.
 */
package rescue.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import rescue.TestData;
import rescue.exception.InvalidTeamException;
import rescue.model.RescueTeam;

class TeamRegistryTest {

    @Test
    @DisplayName("UT-37 Registering a duplicate or incomplete team throws InvalidTeamException")
    void duplicateAndIncompleteTeams() throws Exception {
        TeamRegistry registry = new TeamRegistry();
        registry.registerTeam(TestData.birdTeam("T01", 2));
        assertThrows(InvalidTeamException.class, () -> registry.registerTeam(TestData.birdTeam("t01", 3)));
        assertThrows(InvalidTeamException.class, () -> registry.registerTeam(new RescueTeam("T02", "Empty", 1)));
        assertEquals(1, registry.size());
    }

    @Test
    @DisplayName("UT-38 Teams are found case-insensitively, unknown IDs are rejected and the next ID is suggested")
    void lookup() throws Exception {
        TeamRegistry registry = new TeamRegistry();
        registry.registerTeam(TestData.birdTeam("T01", 2));
        registry.registerTeam(TestData.birdTeam("T09", 2));
        assertEquals("T01", registry.getTeam(" t01 ").getId());
        assertThrows(InvalidTeamException.class, () -> registry.getTeam("T99"));
        assertEquals("T10", registry.suggestNextId());
        assertEquals("T01", registry.getAllTeams().get(0).getId());
    }
}
