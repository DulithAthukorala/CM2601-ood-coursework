/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Unit tests for the Person hierarchy and its validation.
 */
package rescue.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import rescue.model.person.Person;
import rescue.model.person.Reporter;
import rescue.model.person.RescueCoordinator;

class PersonTest {

    @Test
    @DisplayName("UT-11 Reporter must give a phone number or an email address")
    void reporterNeedsContact() {
        assertThrows(IllegalArgumentException.class, () -> new Reporter("Ann", "", ""));
        assertEquals("ann@example.com", new Reporter("Ann", "", "ann@example.com").getContactDetails());
    }

    @Test
    @DisplayName("UT-12 Invalid phone number, email and blank name are rejected")
    void invalidContactDetails() {
        assertThrows(IllegalArgumentException.class, () -> new Reporter("Ann", "call me"));
        assertThrows(IllegalArgumentException.class, () -> new Reporter("Ann", "", "ann.example.com"));
        assertThrows(IllegalArgumentException.class, () -> new Reporter(" ", "07700 900000"));
    }

    @Test
    @DisplayName("UT-13 getRole is overridden by every Person subclass")
    void rolesArePolymorphic() {
        Person reporter = new Reporter("Ann", "07700 900000");
        Person coordinator = new RescueCoordinator("Sam", "s001");
        assertEquals("Reporter", reporter.getRole());
        assertEquals("Rescue Coordinator", coordinator.getRole());
        assertEquals("S001", ((RescueCoordinator) coordinator).getStaffId());
        assertThrows(IllegalArgumentException.class, () -> new RescueCoordinator("Sam", "001"));
    }
}
