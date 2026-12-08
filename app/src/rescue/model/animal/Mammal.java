/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * A mammal (e.g. fox, hedgehog, deer).
 */
package rescue.model.animal;

import rescue.model.AnimalCategory;
import rescue.model.RescueSkill;

/**
 * A mammal. Mammals get a small vulnerability modifier.
 */
public class Mammal extends Animal {

    /**
     * @param species species name (blank means unknown)
     */
    public Mammal(String species) {
        super(species);
    }

    @Override
    public AnimalCategory getCategory() {
        return AnimalCategory.MAMMAL;
    }

    @Override
    public RescueSkill getRequiredSkill() {
        return RescueSkill.MAMMAL_HANDLING;
    }

    @Override
    public int getVulnerabilityModifier() {
        return 3;
    }

    @Override
    public String getHandlingAdvice() {
        return "Wear protective gloves and approach slowly; beware of bites.";
    }
}
