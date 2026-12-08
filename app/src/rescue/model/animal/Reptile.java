/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * A reptile (e.g. snake, lizard, turtle).
 */
package rescue.model.animal;

import rescue.model.AnimalCategory;
import rescue.model.RescueSkill;

/**
 * A reptile. Reptiles are hardy, so they get no vulnerability modifier.
 */
public class Reptile extends Animal {

    /**
     * @param species species name (blank means unknown)
     */
    public Reptile(String species) {
        super(species);
    }

    @Override
    public AnimalCategory getCategory() {
        return AnimalCategory.REPTILE;
    }

    @Override
    public RescueSkill getRequiredSkill() {
        return RescueSkill.REPTILE_HANDLING;
    }

    @Override
    public int getVulnerabilityModifier() {
        return 0;
    }

    @Override
    public String getHandlingAdvice() {
        return "Use a snake hook and gloves; treat as venomous until identified.";
    }
}
