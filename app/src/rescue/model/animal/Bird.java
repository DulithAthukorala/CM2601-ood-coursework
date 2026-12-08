/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * A bird (e.g. pigeon, gull, swan).
 */
package rescue.model.animal;

import rescue.model.AnimalCategory;
import rescue.model.RescueSkill;

/**
 * A bird. Birds are fragile and stress easily, so they get the highest vulnerability modifier.
 */
public class Bird extends Animal {

    /**
     * @param species species name (blank means unknown)
     */
    public Bird(String species) {
        super(species);
    }

    @Override
    public AnimalCategory getCategory() {
        return AnimalCategory.BIRD;
    }

    @Override
    public RescueSkill getRequiredSkill() {
        return RescueSkill.AVIAN_HANDLING;
    }

    @Override
    public int getVulnerabilityModifier() {
        return 5;
    }

    @Override
    public String getHandlingAdvice() {
        return "Place in a dark, ventilated box and keep handling to a minimum.";
    }
}
