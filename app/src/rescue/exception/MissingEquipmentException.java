/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Brief Feature 6(i): assigning a team without the required equipment.
 */
package rescue.exception;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import rescue.model.EnumText;
import rescue.model.EquipmentType;

/**
 * Thrown when a team is assigned to an incident but does not carry all the equipment it needs.
 */
public class MissingEquipmentException extends RescueSystemException {

    private final Set<EquipmentType> missingEquipment;

    /**
     * Creates the exception.
     *
     * @param teamId           the team that was chosen
     * @param missingEquipment the equipment types the team does not have
     */
    public MissingEquipmentException(String teamId, Set<EquipmentType> missingEquipment) {
        super("Team " + teamId + " is missing required equipment: " + EnumText.labels(missingEquipment));
        this.missingEquipment = missingEquipment.isEmpty()
                ? EnumSet.noneOf(EquipmentType.class) : EnumSet.copyOf(missingEquipment);
    }

    /**
     * @return a read-only copy of the missing equipment types
     */
    public Set<EquipmentType> getMissingEquipment() {
        return Collections.unmodifiableSet(this.missingEquipment);
    }
}
