/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Helper methods to read and write CSV lines.
 */
package rescue.io;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Static helper methods for CSV text. Fields that contain a comma, a quote or a line break
 * are written inside double quotes, and quotes inside them are doubled (standard CSV rules).
 */
public final class CsvUtil {

    private CsvUtil() {
        // utility class: not instantiable
    }

    /**
     * Escapes one field for writing.
     *
     * @param field the field value (null is written as an empty field)
     * @return the escaped field
     */
    public static String escape(String field) {
        if (field == null) {
            return "";
        }
        String clean = field.replace("\r", " ").replace("\n", " ");
        if (clean.contains(",") || clean.contains("\"")) {
            return "\"" + clean.replace("\"", "\"\"") + "\"";
        }
        return clean;
    }

    /**
     * Joins fields into one CSV line (variable number of arguments).
     *
     * @param fields the field values
     * @return the CSV line
     */
    public static String join(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(fields[i]));
        }
        return sb.toString();
    }

    /**
     * Joins enum constants with semicolons, e.g. "BIRD;MAMMAL", for list columns.
     *
     * @param values the enum constants
     * @return the joined names
     */
    public static String joinEnums(Collection<? extends Enum<?>> values) {
        StringBuilder sb = new StringBuilder();
        for (Enum<?> value : values) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(value.name());
        }
        return sb.toString();
    }

    /**
     * Splits a list column ("A;B;C") into trimmed, non-empty parts.
     *
     * @param text the column value
     * @return the parts (empty list for a blank column)
     */
    public static List<String> splitList(String text) {
        List<String> parts = new ArrayList<>();
        if (text == null) {
            return parts;
        }
        for (String part : text.split(";")) {
            if (!part.trim().isEmpty()) {
                parts.add(part.trim());
            }
        }
        return parts;
    }

    /**
     * Splits one CSV line into fields, handling quoted fields and doubled quotes.
     *
     * @param line the CSV line
     * @return the field values
     * @throws IllegalArgumentException if a quoted field is not closed
     */
    public static String[] parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"'); // doubled quote inside a quoted field
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (inQuotes) {
            throw new IllegalArgumentException("Unclosed quote in CSV line.");
        }
        fields.add(current.toString().trim());
        return fields.toArray(new String[0]);
    }
}
