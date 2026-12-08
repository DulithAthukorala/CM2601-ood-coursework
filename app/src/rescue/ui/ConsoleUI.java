/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * The console user interface: loads data, shows the main menu and saves data.
 */
package rescue.ui;

import java.util.Scanner;

import rescue.concurrency.ConcurrentProcessor;
import rescue.exception.DataFileException;
import rescue.io.FileManager;
import rescue.io.LoadResult;
import rescue.model.RescueIncident;
import rescue.model.RescueTeam;
import rescue.service.IncidentManager;
import rescue.service.TeamRegistry;

/**
 * The console application. It owns the services, loads the CSV files at start-up,
 * shows the main menu for the three kinds of user and saves after every change.
 */
public class ConsoleUI {

    private final IncidentManager manager;
    private final TeamRegistry registry;
    private final FileManager fileManager;
    private final ConcurrentProcessor processor;
    private final InputHelper input;
    private final TablePrinter printer;
    private final ReporterMenu reporterMenu;
    private final CoordinatorMenu coordinatorMenu;
    private final TeamMenu teamMenu;

    /**
     * @param manager     the incident manager (holds the team registry)
     * @param fileManager reads and writes the data files
     * @param processor   runs concurrent batches
     * @param scanner     console input
     */
    public ConsoleUI(IncidentManager manager, FileManager fileManager, ConcurrentProcessor processor,
                     Scanner scanner) {
        this.manager = manager;
        this.registry = manager.getTeamRegistry();
        this.fileManager = fileManager;
        this.processor = processor;
        this.input = new InputHelper(scanner);
        this.printer = new TablePrinter(System.out);
        this.reporterMenu = new ReporterMenu(this);
        this.coordinatorMenu = new CoordinatorMenu(this);
        this.teamMenu = new TeamMenu(this);
    }

    /**
     * Runs the application until the user chooses Save and Exit (or the input ends).
     */
    public void start() {
        this.printer.title("URBAN WILDLIFE RESCUE COORDINATION SYSTEM   (CM2601 - Dulith Athukorala, 2522834)");
        this.printer.info("Choose your role from the menu. Type the number of an option and press Enter.");
        loadData();
        try {
            boolean running = true;
            while (running) {
                this.printer.title("MAIN MENU   |   incidents: " + this.manager.size() + " ("
                        + this.manager.getPendingByPriority().size() + " pending)   teams: " + this.registry.size());
                System.out.println("   1. Reporter            - report an animal in need of rescue");
                System.out.println("   2. Rescue Coordinator  - prioritise incidents, manage and assign teams, reports");
                System.out.println("   3. Rescue Team         - view your incidents and update their status");
                System.out.println("   0. Save and exit");
                int choice = this.input.readInt("Choose an option", 0, 3);
                switch (choice) {
                    case 1: this.reporterMenu.run(); break;
                    case 2: this.coordinatorMenu.run(); break;
                    case 3: this.teamMenu.run(); break;
                    default: running = false; break;
                }
            }
        } catch (InputClosedException e) {
            this.printer.info("Input ended.");
        }
        saveAll();
        this.printer.info("Data saved. Goodbye.");
    }

    /**
     * Loads teams and then incidents from the data folder, replacing what is in memory.
     * A missing or unreadable file is reported and the program continues with no data.
     */
    public void loadData() {
        this.manager.clear();
        this.registry.clear();
        this.printer.info("Loading data from " + this.fileManager.getDataDir().toAbsolutePath());
        try {
            LoadResult<RescueTeam> teams = this.fileManager.loadTeams(this.registry);
            showLoadResult("Teams", teams);
        } catch (DataFileException e) {
            this.printer.warning(e.getMessage() + " - starting with no teams.");
        }
        try {
            LoadResult<RescueIncident> incidents = this.fileManager.loadIncidents(this.manager);
            showLoadResult("Incidents", incidents);
        } catch (DataFileException e) {
            this.printer.warning(e.getMessage() + " - starting with no incidents.");
        }
    }

    private void showLoadResult(String what, LoadResult<?> result) {
        this.printer.success(what + ": " + result.getLoadedCount() + " loaded, "
                + result.getRejectedCount() + " invalid row(s) skipped.");
        for (String error : result.getErrors()) {
            this.printer.warning(error);
        }
    }

    /**
     * Saves incidents (new reports, assignments and status changes). If saving fails the data
     * stays in memory and is saved again after the next change or on exit.
     */
    public void saveIncidents() {
        try {
            this.fileManager.saveIncidents(this.manager.getAllIncidents());
        } catch (DataFileException e) {
            this.printer.error(e.getMessage());
            this.printer.info("Your changes are kept in memory and will be saved again later.");
        }
    }

    /**
     * Saves the team profiles.
     */
    public void saveTeams() {
        try {
            this.fileManager.saveTeams(this.registry.getAllTeams());
        } catch (DataFileException e) {
            this.printer.error(e.getMessage());
            this.printer.info("Your changes are kept in memory and will be saved again later.");
        }
    }

    /**
     * Saves teams and incidents.
     */
    public void saveAll() {
        saveTeams();
        saveIncidents();
    }

    /**
     * Adds a line to the activity log; a failure is shown as a warning only.
     */
    public void logActivity(RescueIncident incident, String action, String performedBy) {
        try {
            this.fileManager.appendActivityLog(incident, action, performedBy);
        } catch (DataFileException e) {
            this.printer.warning(e.getMessage());
        }
    }

    public IncidentManager getManager() {
        return this.manager;
    }

    public TeamRegistry getRegistry() {
        return this.registry;
    }

    public FileManager getFileManager() {
        return this.fileManager;
    }

    public ConcurrentProcessor getProcessor() {
        return this.processor;
    }

    public InputHelper getInput() {
        return this.input;
    }

    public TablePrinter getPrinter() {
        return this.printer;
    }
}
