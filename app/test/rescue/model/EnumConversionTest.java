/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Unit tests for text-to-enum conversion and priority bands.
 */
package rescue.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import rescue.exception.InvalidAnimalTypeException;
import rescue.exception.InvalidPriorityException;
import rescue.exception.InvalidTeamException;

class EnumConversionTest {

    @Test
    @DisplayName("UT-05 Enum conversion ignores case, spaces and surrounding blanks")
    void lenientConversion() throws Exception {
        assertEquals(AnimalCategory.BIRD, AnimalCategory.fromString("  bird "));
        assertEquals(RescueSkill.FIRST_AID, RescueSkill.fromString("first aid"));
        assertEquals(IncidentStatus.IN_PROGRESS, IncidentStatus.fromString("In-Progress"));
        assertEquals("Pending Assignment", IncidentStatus.PENDING_ASSIGNMENT.getLabel());
    }

    @Test
    @DisplayName("UT-06 Invalid animal type throws InvalidAnimalTypeException (brief 6a)")
    void invalidAnimalType() {
        InvalidAnimalTypeException e = assertThrows(InvalidAnimalTypeException.class,
                () -> AnimalCategory.fromString("dragon"));
        assertTrue(e.getMessage().contains("BIRD, REPTILE, MAMMAL"));
    }

    @Test
    @DisplayName("UT-07 Invalid condition, environment or level throws InvalidPriorityException (brief 6b)")
    void invalidPriorityInformation() {
        assertThrows(InvalidPriorityException.class, () -> AnimalCondition.fromString("sleepy"));
        assertThrows(InvalidPriorityException.class, () -> EnvironmentType.fromString("space"));
        assertThrows(InvalidPriorityException.class, () -> PriorityLevel.fromString("URGENT"));
    }

    @Test
    @DisplayName("UT-08 Invalid team status throws InvalidTeamException (brief 6d)")
    void invalidTeamStatus() {
        assertThrows(InvalidTeamException.class, () -> TeamStatus.fromString("busy"));
    }

    @Test
    @DisplayName("UT-09 Priority score bands map to Critical, High, Medium and Low at the boundaries")
    void priorityBands() {
        assertEquals(PriorityLevel.CRITICAL, PriorityLevel.fromScore(100));
        assertEquals(PriorityLevel.CRITICAL, PriorityLevel.fromScore(75));
        assertEquals(PriorityLevel.HIGH, PriorityLevel.fromScore(74));
        assertEquals(PriorityLevel.HIGH, PriorityLevel.fromScore(55));
        assertEquals(PriorityLevel.MEDIUM, PriorityLevel.fromScore(54));
        assertEquals(PriorityLevel.MEDIUM, PriorityLevel.fromScore(35));
        assertEquals(PriorityLevel.LOW, PriorityLevel.fromScore(34));
        assertEquals(PriorityLevel.LOW, PriorityLevel.fromScore(0));
    }

    @Test
    @DisplayName("UT-10 Incident status allows only the defined life-cycle transitions")
    void statusTransitions() {
        assertTrue(IncidentStatus.PENDING_ASSIGNMENT.canMoveTo(IncidentStatus.ASSIGNED));
        assertTrue(IncidentStatus.ASSIGNED.canMoveTo(IncidentStatus.IN_PROGRESS));
        assertTrue(IncidentStatus.IN_PROGRESS.canMoveTo(IncidentStatus.COMPLETED));
        assertTrue(IncidentStatus.ASSIGNED.canMoveTo(IncidentStatus.CANCELLED));
        assertFalse(IncidentStatus.PENDING_ASSIGNMENT.canMoveTo(IncidentStatus.COMPLETED));
        assertFalse(IncidentStatus.COMPLETED.canMoveTo(IncidentStatus.CANCELLED));
        assertFalse(IncidentStatus.CANCELLED.canMoveTo(IncidentStatus.PENDING_ASSIGNMENT));
        assertTrue(IncidentStatus.IN_PROGRESS.isActive());
        assertTrue(IncidentStatus.CANCELLED.isClosed());
    }
}
