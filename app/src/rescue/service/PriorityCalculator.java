/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Assesses incident priority using a PriorityStrategy.
 */
package rescue.service;

import rescue.exception.InvalidPriorityException;
import rescue.model.PriorityLevel;
import rescue.model.RescueIncident;

/**
 * Calculates an incident's priority score and category (brief Feature 3).
 * The scoring rule is supplied as a {@link PriorityStrategy}.
 */
public class PriorityCalculator {

    public static final int MAX_SCORE = 100;

    private PriorityStrategy strategy;

    /**
     * Creates a calculator that uses the default weighted rule.
     */
    public PriorityCalculator() {
        this(new WeightedPriorityStrategy());
    }

    /**
     * Overloaded constructor that uses the given rule.
     *
     * @param strategy the scoring rule
     */
    public PriorityCalculator(PriorityStrategy strategy) {
        setStrategy(strategy);
    }

    public PriorityStrategy getStrategy() {
        return this.strategy;
    }

    public void setStrategy(PriorityStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("A priority strategy is required.");
        }
        this.strategy = strategy;
    }

    /**
     * Calculates the score (limited to 0..100), maps it to a level and stores both on the incident.
     *
     * @param incident the incident to assess
     * @return the priority level (Critical, High, Medium or Low)
     * @throws InvalidPriorityException if the priority information is invalid
     */
    public PriorityLevel assess(RescueIncident incident) throws InvalidPriorityException {
        int score = this.strategy.calculateScore(incident);
        score = Math.max(0, Math.min(MAX_SCORE, score));
        PriorityLevel level = PriorityLevel.fromScore(score);
        incident.setPriority(score, level);
        return level;
    }
}
