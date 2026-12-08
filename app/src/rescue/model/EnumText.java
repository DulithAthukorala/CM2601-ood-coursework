/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Helper used by the enums to convert between user text and enum constants.
 */
package rescue.model;

/**
 * Small helper shared by the enums in this package.
 * It turns user text such as " rooftop " or "first aid" into the constant name
 * format ("ROOFTOP", "FIRST_AID") and back into readable labels ("First Aid").
 * The class is final with a private constructor because it only holds static methods.
 */
public final class EnumText {

    private EnumText() {
        // not instantiable
    }

    /**
     * Normalises user text into enum constant format.
     *
     * @param text the text typed by the user or read from a file
     * @return the upper-case text with spaces and dashes replaced by underscores, or "" for null
     */
    public static String normalise(String text) {
        if (text == null) {
            return "";
        }
        return text.trim().toUpperCase().replace(' ', '_').replace('-', '_');
    }

    /**
     * Converts an enum constant name into a readable label, e.g. PENDING_ASSIGNMENT to "Pending Assignment".
     *
     * @param constant the enum constant
     * @return the readable label
     */
    public static String label(Enum<?> constant) {
        String[] words = constant.name().toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }

    /**
     * Lists all constants of an enum as a comma separated string (used in error messages and menus).
     *
     * @param values the enum values
     * @return e.g. "BIRD, REPTILE, MAMMAL"
     */
    public static String options(Enum<?>[] values) {
        StringBuilder sb = new StringBuilder();
        for (Enum<?> value : values) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(value.name());
        }
        return sb.toString();
    }

    /**
     * Converts several constants into readable labels, e.g. "Net, Ladder".
     *
     * @param values the enum constants
     * @return the labels separated by commas
     */
    public static String labels(Iterable<? extends Enum<?>> values) {
        StringBuilder sb = new StringBuilder();
        for (Enum<?> value : values) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(label(value));
        }
        return sb.toString();
    }
}
