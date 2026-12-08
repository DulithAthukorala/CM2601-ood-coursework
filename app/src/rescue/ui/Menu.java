/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Abstract base class of the role menus.
 */
package rescue.ui;

import rescue.exception.RescueSystemException;

/**
 * A console menu. {@link #run()} is a template method: it shows the options, reads a valid
 * choice and calls {@link #handleChoice(int)}, which each subclass overrides. Any business
 * error is caught here and shown to the user, so one failed action never stops the program.
 */
public abstract class Menu {

    protected final ConsoleUI ui;
    protected final InputHelper input;
    protected final TablePrinter printer;

    /**
     * @param ui the application, which gives access to the services
     */
    protected Menu(ConsoleUI ui) {
        this.ui = ui;
        this.input = ui.getInput();
        this.printer = ui.getPrinter();
    }

    /**
     * @return the title shown above the options
     */
    protected abstract String getTitle();

    /**
     * @return the option texts; option 1 is at index 0
     */
    protected abstract String[] getOptions();

    /**
     * Carries out the chosen option.
     *
     * @param choice the option number (1 or more)
     * @throws RescueSystemException if the action fails for a business reason
     */
    protected abstract void handleChoice(int choice) throws RescueSystemException;

    /**
     * Runs before the menu opens, e.g. to identify the user. Override when needed.
     *
     * @return true to open the menu, false to go back
     */
    protected boolean onEnter() {
        return true;
    }

    /**
     * Shows the menu until the user chooses 0 (Back).
     */
    public final void run() {
        if (!onEnter()) {
            return;
        }
        while (true) {
            this.printer.title(getTitle());
            String[] options = getOptions();
            for (int i = 0; i < options.length; i++) {
                System.out.printf("  %2d. %s%n", i + 1, options[i]);
            }
            System.out.printf("  %2d. %s%n", 0, "Back to main menu");
            int choice = this.input.readInt("Choose an option", 0, options.length);
            if (choice == 0) {
                return;
            }
            try {
                handleChoice(choice);
            } catch (RescueSystemException e) {
                this.printer.error(e.getMessage()); // e.g. TeamUnavailableException, MissingEquipmentException
            } catch (IllegalArgumentException e) {
                this.printer.error(e.getMessage());
            }
            this.input.pause();
        }
    }
}
