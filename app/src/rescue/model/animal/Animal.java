/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Abstract base class of all animals.
 */
package rescue.model.animal;

import rescue.exception.InvalidAnimalTypeException;
import rescue.model.AnimalCategory;
import rescue.model.RescueSkill;

/**
 * An animal involved in an incident. The class is abstract because only concrete
 * kinds of animal (Bird, Reptile, Mammal) can exist. Each subclass overrides the
 * abstract methods, so callers can treat any animal polymorphically.
 */
public abstract class Animal {

    /** Species used when the reporter does not know it. */
    public static final String UNKNOWN_SPECIES = "Unknown";

    private String species;

    /**
     * Constructor used by the subclasses.
     *
     * @param species species name, e.g. "Pigeon" (blank means unknown)
     */
    protected Animal(String species) {
        setSpecies(species);
    }

    /**
     * Factory method that creates the right subclass for a category.
     *
     * @param category the animal category
     * @param species  species name (blank means unknown)
     * @return a Bird, Reptile or Mammal object
     * @throws InvalidAnimalTypeException if the category is missing
     */
    public static Animal create(AnimalCategory category, String species) throws InvalidAnimalTypeException {
        if (category == null) {
            throw new InvalidAnimalTypeException("The animal type is missing.");
        }
        switch (category) {
            case BIRD:
                return new Bird(species);
            case REPTILE:
                return new Reptile(species);
            case MAMMAL:
                return new Mammal(species);
            default:
                throw new InvalidAnimalTypeException("Unsupported animal type: " + category);
        }
    }

    public String getSpecies() {
        return this.species;
    }

    /**
     * @param species species name; blank or null is stored as "Unknown"
     */
    public void setSpecies(String species) {
        if (species == null || species.trim().isEmpty()) {
            this.species = UNKNOWN_SPECIES;
        } else {
            this.species = species.trim();
        }
    }

    /**
     * @return the category this animal belongs to
     */
    public abstract AnimalCategory getCategory();

    /**
     * @return the handling skill a team needs for this kind of animal
     */
    public abstract RescueSkill getRequiredSkill();

    /**
     * @return extra priority points for how vulnerable this kind of animal is
     */
    public abstract int getVulnerabilityModifier();

    /**
     * @return short advice for the rescue team on handling this kind of animal
     */
    public abstract String getHandlingAdvice();

    @Override
    public String toString() {
        return getCategory().getLabel() + " (" + this.species + ")";
    }
}
