/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * The default additive priority-scoring rule.
 */
package rescue.service;

import rescue.exception.InvalidPriorityException;
import rescue.model.RescueIncident;

/**
 * Adds weighted points for each factor in brief Feature 3:
 * <pre>
 *   condition      INJURED 40, TRAPPED 35, ABANDONED 25, DISPLACED 15
 *   danger         +30 if the animal is in immediate danger
 *   animals        1 = 0, 2-5 = 8, 6 or more = 15
 *   environment    ROAD 15, WATER 15, ROOFTOP 12, TREE 10, RESIDENTIAL 5, PARK 2
 *   vulnerability  Bird 5, Mammal 3, Reptile 0
 * </pre>
 */
public class WeightedPriorityStrategy implements PriorityStrategy {

    public static final int DANGER_POINTS = 30;
    public static final int SMALL_GROUP_POINTS = 8;
    public static final int LARGE_GROUP_POINTS = 15;
    public static final int LARGE_GROUP_SIZE = 6;

    @Override
    public int calculateScore(RescueIncident incident) throws InvalidPriorityException {
        if (incident == null || incident.getCondition() == null || incident.getLocation() == null) {
            throw new InvalidPriorityException("Priority information is missing for this incident.");
        }
        if (incident.getNumberOfAnimals() < 1) {
            throw new InvalidPriorityException("Number of animals must be at least 1.");
        }
        int score = incident.getCondition().getSeverityPoints();
        if (incident.isImmediateDanger()) {
            score += DANGER_POINTS;
        }
        score += countPoints(incident.getNumberOfAnimals());
        score += incident.getLocation().getEnvironment().getRiskPoints();
        score += incident.getAnimal().getVulnerabilityModifier(); // polymorphic call
        return score;
    }

    /**
     * @param numberOfAnimals how many animals are involved
     * @return the points for the group size
     */
    private int countPoints(int numberOfAnimals) {
        if (numberOfAnimals >= LARGE_GROUP_SIZE) {
            return LARGE_GROUP_POINTS;
        }
        if (numberOfAnimals >= 2) {
            return SMALL_GROUP_POINTS;
        }
        return 0;
    }

    @Override
    public String getName() {
        return "Weighted points (condition + danger + count + environment + vulnerability)";
    }
}
