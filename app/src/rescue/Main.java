/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Application entry point: creates the objects and starts the console UI.
 */
package rescue;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

import rescue.concurrency.ConcurrentProcessor;
import rescue.io.AppLogger;
import rescue.io.FileManager;
import rescue.service.IncidentManager;
import rescue.service.TeamRegistry;
import rescue.ui.ConsoleUI;

/**
 * Entry point of the Urban Wildlife Rescue Coordination System.
 * Run it from the application folder so that the relative "data" and "logs" folders are found.
 */
public class Main {

    /** Number of worker threads used for concurrent batches. */
    public static final int WORKER_THREADS = 4;

    /**
     * Wires the objects together and starts the console UI.
     *
     * @param args optional: a different data folder (default "data")
     */
    public static void main(String[] args) {
        Path dataDir = Paths.get(args.length > 0 ? args[0] : "data");
        if (!AppLogger.setup(Paths.get("logs"))) {
            System.out.println("Note: the log file could not be opened; continuing without a log.");
        }
        TeamRegistry registry = new TeamRegistry();
        IncidentManager manager = new IncidentManager(registry);
        FileManager fileManager = new FileManager(dataDir);
        ConcurrentProcessor processor = new ConcurrentProcessor(manager, WORKER_THREADS);
        try (Scanner scanner = new Scanner(System.in)) {
            new ConsoleUI(manager, fileManager, processor, scanner).start();
        }
    }
}
