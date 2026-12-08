/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Menu for members of the public and staff who report incidents.
 */
package rescue.ui;

import java.util.Set;

import rescue.exception.RescueSystemException;
import rescue.model.AnimalCategory;
import rescue.model.AnimalCondition;
import rescue.model.EnvironmentType;
import rescue.model.EquipmentType;
import rescue.model.Location;
import rescue.model.RescueIncident;
import rescue.model.person.Reporter;

/**
 * Reporter menu: use case "Report Incident" (brief Feature 1).
 */
public class ReporterMenu extends Menu {

    public ReporterMenu(ConsoleUI ui) {
        super(ui);
    }

    @Override
    protected String getTitle() {
        return "REPORTER - report an injured, trapped, displaced or abandoned animal";
    }

    @Override
    protected String[] getOptions() {
        return new String[] {"Report a new incident"};
    }

    @Override
    protected void handleChoice(int choice) throws RescueSystemException {
        reportIncident();
    }

    /**
     * Collects the incident details (each one validated as it is typed), then reports it.
     * The system generates the ID and assesses the priority.
     *
     * @throws RescueSystemException if the incident cannot be created
     */
    private void reportIncident() throws RescueSystemException {
        this.printer.info("Answer each question. Type the number or the name of an option.");
        boolean staff = this.input.readInt("Are you (1) a member of the public or (2) a staff member?", 1, 2) == 2;
        AnimalCategory category = this.input.readEnum("Animal type", AnimalCategory.values());
        String species = this.input.readOptional("Species, e.g. pigeon, fox, corn snake");
        AnimalCondition condition = this.input.readEnum("Condition of the animal", AnimalCondition.values());
        String place = this.input.readNonBlank("Approximate location (street, landmark)");
        EnvironmentType environment = this.input.readEnum("Type of place", EnvironmentType.values());
        Location location = new Location(place, environment); // throws MissingLocationException if blank
        int count = this.input.readInt("Number of animals involved", 1, 500);
        boolean danger = this.input.readYesNo("Is the animal in immediate danger?");
        Set<EquipmentType> needs = this.input.readEnumSet("Special requirements", EquipmentType.values(), false);
        Reporter reporter = readReporter(staff);

        RescueIncident incident = this.ui.getManager().reportIncident(category, species, condition, location,
                count, danger, needs, reporter);
        this.ui.saveIncidents();
        this.ui.logActivity(incident, "REPORTED", reporter.getName());

        this.printer.success("Incident reported. Your incident ID is " + incident.getId() + ".");
        this.printer.info("Priority: " + incident.getPriorityLevel().getLabel() + " (score "
                + incident.getPriorityScore() + "). A coordinator will assign a rescue team.");
        this.printer.printIncidentDetails(incident);
    }

    /**
     * Reads the reporter's contact details until they are valid.
     *
     * @param staff true if the reporter is a staff member
     * @return the reporter
     */
    private Reporter readReporter(boolean staff) {
        this.printer.info("Contact details (a phone number or an email address is required).");
        while (true) {
            String name = this.input.readNonBlank("Your name");
            if (staff) {
                name = name + " (Staff)";
            }
            String phone = this.input.readPhone("Phone number", false);
            String email = this.input.readOptional("Email address");
            try {
                return new Reporter(name, phone, email); // validates phone, email and that one is given
            } catch (IllegalArgumentException e) {
                InputHelper.showInvalid(e.getMessage() + " Please enter the contact details again.");
            }
        }
    }
}
