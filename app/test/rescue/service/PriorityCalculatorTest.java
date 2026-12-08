/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Unit tests for the priority calculation (brief Feature 3).
 */
package rescue.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import rescue.TestData;
import rescue.exception.InvalidPriorityException;
import rescue.model.AnimalCategory;
import rescue.model.AnimalCondition;
import rescue.model.EnvironmentType;
import rescue.model.PriorityLevel;
import rescue.model.RescueIncident;

class PriorityCalculatorTest {

    private final PriorityCalculator calculator = new PriorityCalculator();

    @Test
    @DisplayName("UT-26 Injured bird in danger on a road scores 40+30+8+15+5 = 98 (Critical)")
    void criticalScore() throws Exception {
        RescueIncident incident = TestData.incident("INC-0001", AnimalCategory.BIRD, AnimalCondition.INJURED,
                EnvironmentType.ROAD, 3, true);
        assertEquals(PriorityLevel.CRITICAL, this.calculator.assess(incident));
        assertEquals(98, incident.getPriorityScore());
    }

    @Test
    @DisplayName("UT-27 Displaced reptile in a park scores 15+0+0+2+0 = 17 (Low)")
    void lowScore() throws Exception {
        RescueIncident incident = TestData.incident("INC-0001", AnimalCategory.REPTILE, AnimalCondition.DISPLACED,
                EnvironmentType.PARK, 1, false);
        assertEquals(PriorityLevel.LOW, this.calculator.assess(incident));
        assertEquals(17, incident.getPriorityScore());
    }

    @Test
    @DisplayName("UT-28 Trapped mammal group of six in a tree scores 35+0+15+10+3 = 63 (High)")
    void highScoreWithLargeGroup() throws Exception {
        RescueIncident incident = TestData.incident("INC-0001", AnimalCategory.MAMMAL, AnimalCondition.TRAPPED,
                EnvironmentType.TREE, 6, false);
        assertEquals(PriorityLevel.HIGH, this.calculator.assess(incident));
        assertEquals(63, incident.getPriorityScore());
    }

    @Test
    @DisplayName("UT-29 A custom strategy (overloaded constructor) is used and its score is limited to 100")
    void customStrategyIsClamped() throws Exception {
        PriorityStrategy alwaysHuge = new PriorityStrategy() {
            @Override
            public int calculateScore(RescueIncident incident) {
                return 250;
            }

            @Override
            public String getName() {
                return "test";
            }
        };
        RescueIncident incident = TestData.simpleBird("INC-0001");
        assertEquals(PriorityLevel.CRITICAL, new PriorityCalculator(alwaysHuge).assess(incident));
        assertEquals(100, incident.getPriorityScore());
    }

    @Test
    @DisplayName("UT-30 Missing incident data throws InvalidPriorityException")
    void missingDataRejected() {
        assertThrows(InvalidPriorityException.class,
                () -> new WeightedPriorityStrategy().calculateScore(null));
    }
}
