/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Value object describing where an incident happened.
 */
package rescue.model;

import rescue.exception.MissingLocationException;

/**
 * The approximate location of an incident: a free-text description (street, landmark)
 * and the type of environment, which affects risk and required skills.
 * The class is immutable: fields are final and there are no setters.
 */
public class Location {

    private final String description;
    private final EnvironmentType environment;

    /**
     * Creates a location.
     *
     * @param description approximate location, e.g. "Union Street, near the bus stop"
     * @param environment type of environment
     * @throws MissingLocationException if the description is blank or the environment is missing
     */
    public Location(String description, EnvironmentType environment) throws MissingLocationException {
        if (description == null || description.trim().isEmpty()) {
            throw new MissingLocationException("The location of the incident is missing.");
        }
        if (environment == null) {
            throw new MissingLocationException("The environment type of the location is missing.");
        }
        this.description = description.trim();
        this.environment = environment;
    }

    public String getDescription() {
        return this.description;
    }

    public EnvironmentType getEnvironment() {
        return this.environment;
    }

    @Override
    public String toString() {
        return this.description + " (" + this.environment.getLabel() + ")";
    }
}
