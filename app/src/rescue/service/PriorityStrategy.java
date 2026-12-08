/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Interface for interchangeable priority-scoring rules.
 */
package rescue.service;

import rescue.exception.InvalidPriorityException;
import rescue.model.RescueIncident;

/**
 * A rule for calculating an incident's priority score (Strategy pattern).
 * Different organisations could plug in different rules without changing PriorityCalculator.
 */
public interface PriorityStrategy {

    /**
     * @param incident the incident to score
     * @return the raw priority score
     * @throws InvalidPriorityException if the incident's priority information is missing or invalid
     */
    int calculateScore(RescueIncident incident) throws InvalidPriorityException;

    /**
     * @return a short name of the rule, shown to the coordinator
     */
    String getName();
}
