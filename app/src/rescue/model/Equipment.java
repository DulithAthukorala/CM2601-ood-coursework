/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * A piece of rescue equipment and how many of it a team holds.
 */
package rescue.model;

/**
 * Equipment carried by a rescue team. Equipment exists on its own and can be moved
 * between teams, so the team-equipment relationship is an aggregation.
 */
public class Equipment {

    private final EquipmentType type;
    private int quantity;

    /**
     * Creates equipment.
     *
     * @param type     the equipment type
     * @param quantity how many items (at least 1)
     */
    public Equipment(EquipmentType type, int quantity) {
        if (type == null) {
            throw new IllegalArgumentException("Equipment type is required.");
        }
        this.type = type;
        setQuantity(quantity);
    }

    /**
     * Overloaded constructor for a single item.
     *
     * @param type the equipment type
     */
    public Equipment(EquipmentType type) {
        this(type, 1);
    }

    public EquipmentType getType() {
        return this.type;
    }

    public int getQuantity() {
        return this.quantity;
    }

    /**
     * @param quantity new quantity, must be at least 1
     */
    public void setQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Equipment quantity must be at least 1.");
        }
        this.quantity = quantity;
    }

    /**
     * @return the CSV form, e.g. "LADDER:2"
     */
    public String toCsv() {
        return this.type.name() + ":" + this.quantity;
    }

    /**
     * Parses the CSV form "TYPE:quantity" (the quantity is optional and defaults to 1).
     *
     * @param text text such as "LADDER:2"
     * @return the equipment
     * @throws IllegalArgumentException if the type or quantity is invalid
     */
    public static Equipment parse(String text) {
        String[] parts = text.split(":");
        EquipmentType type = EquipmentType.fromString(parts[0]);
        if (parts.length == 1) {
            return new Equipment(type);
        }
        try {
            return new Equipment(type, Integer.parseInt(parts[1].trim()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid equipment quantity in '" + text + "'.");
        }
    }

    @Override
    public String toString() {
        return this.type.getLabel() + " x" + this.quantity;
    }
}
