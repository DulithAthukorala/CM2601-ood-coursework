/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Reads and validates console input, asking again until the input is valid.
 */
package rescue.ui;

import java.util.EnumSet;
import java.util.Scanner;
import java.util.Set;

import rescue.model.EnumText;
import rescue.model.person.Person;

/**
 * Reads console input. Every method keeps asking until the user types a valid value,
 * so invalid input never reaches the rest of the system.
 */
public class InputHelper {

    private final Scanner scanner;

    /**
     * @param scanner the scanner to read from (System.in in the application, a String in tests)
     */
    public InputHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    /**
     * Shows a prompt and reads one line.
     *
     * @param prompt the prompt text
     * @return the trimmed line
     * @throws InputClosedException if there is no more input
     */
    public String readLine(String prompt) {
        System.out.print(prompt + ": ");
        if (!this.scanner.hasNextLine()) {
            System.out.println();
            throw new InputClosedException();
        }
        return this.scanner.nextLine().trim();
    }

    /**
     * Prints an input error in a consistent format.
     */
    public static void showInvalid(String message) {
        System.out.println("  ! " + message);
    }

    /**
     * Reads text that must not be empty.
     *
     * @param prompt the prompt
     * @return the text
     */
    public String readNonBlank(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (!text.isEmpty()) {
                return text;
            }
            showInvalid("This value is required.");
        }
    }

    /**
     * Reads text that may be empty.
     *
     * @param prompt the prompt
     * @return the text ("" if the user pressed Enter)
     */
    public String readOptional(String prompt) {
        return readLine(prompt + " (optional, press Enter to skip)");
    }

    /**
     * Reads a phone number in the format accepted by {@link Person}.
     *
     * @param prompt   the prompt
     * @param required false if the user may press Enter to skip
     * @return the phone number ("" if skipped)
     */
    public String readPhone(String prompt, boolean required) {
        while (true) {
            String text = required ? readLine(prompt) : readOptional(prompt);
            if (text.isEmpty() && !required) {
                return text;
            }
            if (text.matches(Person.PHONE_PATTERN)) {
                return text;
            }
            showInvalid("Invalid phone number '" + text + "'. Use 7-20 digits, spaces, +, - or brackets.");
        }
    }

    /**
     * Reads a whole number in a range.
     *
     * @param prompt the prompt
     * @param min    smallest allowed value
     * @param max    largest allowed value
     * @return the number
     */
    public int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt + " [" + min + "-" + max + "]");
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
                showInvalid("Enter a number from " + min + " to " + max + ".");
            } catch (NumberFormatException e) {
                showInvalid("'" + text + "' is not a whole number.");
            }
        }
    }

    /**
     * Reads a yes/no answer.
     *
     * @param prompt the question
     * @return true for yes
     */
    public boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt + " (y/n)").toLowerCase();
            if (text.equals("y") || text.equals("yes")) {
                return true;
            }
            if (text.equals("n") || text.equals("no")) {
                return false;
            }
            showInvalid("Please answer y or n.");
        }
    }

    /**
     * Shows the options of an enum as a numbered list and reads one choice
     * (the number or the name).
     *
     * @param prompt  the prompt
     * @param options the enum values to choose from
     * @param <E>     the enum type
     * @return the chosen constant
     */
    public <E extends Enum<E>> E readEnum(String prompt, E[] options) {
        printOptions(options);
        while (true) {
            String text = readLine(prompt);
            E choice = match(text, options);
            if (choice != null) {
                return choice;
            }
            showInvalid("Invalid choice '" + text + "'. Enter a number 1-" + options.length
                    + " or a name such as " + options[0].name() + ".");
        }
    }

    /**
     * Reads several enum choices separated by commas, e.g. "1,3" or "net, ladder".
     *
     * @param prompt   the prompt
     * @param options  the enum values to choose from
     * @param required true if at least one choice is needed
     * @param <E>      the enum type
     * @return the chosen constants (may be empty if not required)
     */
    public <E extends Enum<E>> Set<E> readEnumSet(String prompt, E[] options, boolean required) {
        printOptions(options);
        String hint = required ? " (comma separated)" : " (comma separated, Enter for none)";
        while (true) {
            String text = readLine(prompt + hint);
            Set<E> chosen = EnumSet.noneOf(options[0].getDeclaringClass());
            boolean valid = true;
            if (!text.isEmpty()) {
                for (String part : text.split(",")) {
                    E choice = match(part, options);
                    if (choice == null) {
                        showInvalid("Invalid choice '" + part.trim() + "'.");
                        valid = false;
                        break;
                    }
                    chosen.add(choice);
                }
            }
            if (valid && required && chosen.isEmpty()) {
                showInvalid("Choose at least one option.");
                valid = false;
            }
            if (valid) {
                return chosen;
            }
        }
    }

    /**
     * Prints enum options as "1) Bird  2) Reptile ...".
     */
    private <E extends Enum<E>> void printOptions(E[] options) {
        StringBuilder sb = new StringBuilder("   ");
        for (int i = 0; i < options.length; i++) {
            sb.append(i + 1).append(") ").append(EnumText.label(options[i])).append("   ");
            if ((i + 1) % 5 == 0 && i + 1 < options.length) {
                sb.append("\n   ");
            }
        }
        System.out.println(sb);
    }

    /**
     * @return the constant chosen by number or by name, or null if the text matches nothing
     */
    private <E extends Enum<E>> E match(String text, E[] options) {
        String trimmed = text.trim();
        try {
            int number = Integer.parseInt(trimmed);
            return (number >= 1 && number <= options.length) ? options[number - 1] : null;
        } catch (NumberFormatException e) {
            String key = EnumText.normalise(trimmed);
            for (E option : options) {
                if (option.name().equals(key)) {
                    return option;
                }
            }
            return null;
        }
    }

    /**
     * Waits for the user to press Enter so they can read the output.
     */
    public void pause() {
        readLine("\nPress Enter to continue");
    }
}
