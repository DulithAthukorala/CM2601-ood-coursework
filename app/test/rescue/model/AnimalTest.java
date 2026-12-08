/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Unit tests for the Animal hierarchy (inheritance and polymorphism).
 */
package rescue.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import rescue.exception.InvalidAnimalTypeException;
import rescue.model.animal.Animal;
import rescue.model.animal.Bird;
import rescue.model.animal.Mammal;
import rescue.model.animal.Reptile;

class AnimalTest {

    @Test
    @DisplayName("UT-01 Factory creates the correct Animal subclass for each category")
    void factoryCreatesSubclasses() throws Exception {
        assertInstanceOf(Bird.class, Animal.create(AnimalCategory.BIRD, "Gull"));
        assertInstanceOf(Reptile.class, Animal.create(AnimalCategory.REPTILE, "Snake"));
        assertInstanceOf(Mammal.class, Animal.create(AnimalCategory.MAMMAL, "Fox"));
    }

    @Test
    @DisplayName("UT-02 Overridden methods give each animal its own skill and vulnerability")
    void polymorphicBehaviour() throws Exception {
        Animal[] animals = {new Bird("Gull"), new Reptile("Snake"), new Mammal("Fox")};
        RescueSkill[] skills = {RescueSkill.AVIAN_HANDLING, RescueSkill.REPTILE_HANDLING, RescueSkill.MAMMAL_HANDLING};
        int[] modifiers = {5, 0, 3};
        for (int i = 0; i < animals.length; i++) {
            assertEquals(skills[i], animals[i].getRequiredSkill());
            assertEquals(modifiers[i], animals[i].getVulnerabilityModifier());
        }
    }

    @Test
    @DisplayName("UT-03 Blank species is stored as Unknown and toString shows category and species")
    void blankSpeciesBecomesUnknown() {
        assertEquals("Unknown", new Bird("  ").getSpecies());
        assertEquals("Mammal (Fox)", new Mammal(" Fox ").toString());
    }

    @Test
    @DisplayName("UT-04 Missing animal type throws InvalidAnimalTypeException")
    void missingCategoryRejected() {
        assertThrows(InvalidAnimalTypeException.class, () -> Animal.create(null, "Gull"));
    }
}
