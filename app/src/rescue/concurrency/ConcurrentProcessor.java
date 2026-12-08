/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Runs batch work (reports, priorities, team searches) on a pool of threads.
 */
package rescue.concurrency;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

import rescue.exception.InvalidCsvDataException;
import rescue.exception.RescueSystemException;
import rescue.exception.TeamUnavailableException;
import rescue.io.AppLogger;
import rescue.io.CsvRow;
import rescue.io.FileManager;
import rescue.model.AnimalCategory;
import rescue.model.AnimalCondition;
import rescue.model.EnvironmentType;
import rescue.model.Location;
import rescue.model.PriorityLevel;
import rescue.model.RescueIncident;
import rescue.model.person.Reporter;
import rescue.model.person.RescueCoordinator;
import rescue.service.IncidentManager;
import rescue.service.TeamMatch;

/**
 * Concurrency (brief Feature 7). Each batch creates a fixed pool of worker threads
 * (ExecutorService), submits one Callable task per item, then collects the results through
 * Futures. A failing task does not stop the others: its exception is caught when its
 * Future is read and recorded as a failure.
 * <p>
 * Shared data is protected by the classes that own it: IncidentManager uses a ConcurrentHashMap,
 * an AtomicInteger for IDs and synchronized assignment, and RescueTeam synchronizes its workload.
 */
public class ConcurrentProcessor {

    private static final Logger LOG = AppLogger.get(ConcurrentProcessor.class);
    private static final int TIMEOUT_SECONDS = 30;

    private final IncidentManager manager;
    private final int threadCount;
    private final AtomicInteger poolNumber;

    /**
     * @param manager     the incident manager shared by all threads
     * @param threadCount number of worker threads (1 to 16)
     */
    public ConcurrentProcessor(IncidentManager manager, int threadCount) {
        if (threadCount < 1 || threadCount > 16) {
            throw new IllegalArgumentException("Thread count must be between 1 and 16.");
        }
        this.manager = manager;
        this.threadCount = threadCount;
        this.poolNumber = new AtomicInteger(0);
    }

    public int getThreadCount() {
        return this.threadCount;
    }

    /**
     * Creates a pool whose threads have readable names such as "worker-2-3" (batch 2, thread 3).
     */
    private ExecutorService createPool() {
        int pool = this.poolNumber.incrementAndGet();
        AtomicInteger threadNumber = new AtomicInteger(0);
        return Executors.newFixedThreadPool(this.threadCount,
                task -> new Thread(task, "worker-" + pool + "-" + threadNumber.incrementAndGet()));
    }

    /**
     * Stops accepting tasks and waits for the running ones to finish.
     */
    private void shutdown(ExecutorService pool) {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * @return the message of the real cause of a failed task
     */
    private static String causeOf(ExecutionException e) {
        Throwable cause = (e.getCause() == null) ? e : e.getCause();
        return cause.getMessage();
    }

    // ------------------------------------------------------------------ 7a: process incoming reports

    /**
     * Processes many incoming reports at the same time. Each row is validated, given a unique
     * ID (AtomicInteger), assessed for priority and stored (ConcurrentHashMap).
     *
     * @param rows the rows read from the incoming reports file
     * @return which reports were created and which were rejected
     */
    public BatchResult processIncomingReports(List<CsvRow> rows) {
        BatchResult result = new BatchResult("Process incoming reports");
        long start = System.currentTimeMillis();
        ExecutorService pool = createPool();
        List<Future<RescueIncident>> futures = new ArrayList<>();
        try {
            for (CsvRow row : rows) {
                Callable<RescueIncident> task = () -> {
                    result.recordCurrentThread();
                    return processReport(row);
                };
                futures.add(pool.submit(task));
            }
            for (int i = 0; i < futures.size(); i++) {
                CsvRow row = rows.get(i);
                try {
                    RescueIncident incident = futures.get(i).get();
                    result.addSuccess(row.getFileName() + " line " + row.getLineNumber() + ": created " + incident.getId() + " "
                            + incident.getAnimal() + " - " + incident.getPriorityLevel().getLabel()
                            + " (" + incident.getPriorityScore() + ")");
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof InvalidCsvDataException) {
                        result.addFailure(causeOf(e)); // message already contains the file and line
                    } else {
                        result.addFailure(row.error(causeOf(e)).getMessage());
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            result.addFailure("Batch interrupted.");
        } finally {
            shutdown(pool);
        }
        result.setElapsedMillis(System.currentTimeMillis() - start);
        LOG.info(result.toString());
        return result;
    }

    /**
     * Validates one incoming report row and reports the incident. Runs on a worker thread.
     *
     * @param row the CSV row (animalType,species,condition,location,environment,numberOfAnimals,
     *            immediateDanger,specialRequirements,reporterName,reporterPhone,reporterEmail)
     * @return the new incident
     * @throws RescueSystemException if any field is invalid
     */
    public RescueIncident processReport(CsvRow row) throws RescueSystemException {
        String[] f = row.getFields(FileManager.INCOMING_COLUMNS);
        Reporter reporter;
        try {
            reporter = new Reporter(f[8], f[9], f[10]);
        } catch (IllegalArgumentException e) {
            throw row.error(e.getMessage());
        }
        AnimalCategory category = AnimalCategory.fromString(f[0]);
        AnimalCondition condition = AnimalCondition.fromString(f[2]);
        Location location = new Location(f[3], EnvironmentType.fromString(f[4]));
        int count = FileManager.parseInt(row, f[5], "numberOfAnimals");
        boolean danger = FileManager.parseYesNo(row, f[6]);
        try {
            return this.manager.reportIncident(category, f[1], condition, location, count, danger,
                    FileManager.parseEquipmentSet(f[7]), reporter);
        } catch (IllegalArgumentException e) {
            throw row.error(e.getMessage());
        }
    }

    // ------------------------------------------------------------------ 7b: calculate priorities

    /**
     * Re-calculates the priority of several incidents at the same time.
     *
     * @param incidents the incidents to assess
     * @return the outcome for each incident
     */
    public BatchResult recalculatePriorities(List<RescueIncident> incidents) {
        BatchResult result = new BatchResult("Calculate incident priorities");
        long start = System.currentTimeMillis();
        ExecutorService pool = createPool();
        List<Future<PriorityLevel>> futures = new ArrayList<>();
        try {
            for (RescueIncident incident : incidents) {
                futures.add(pool.submit(() -> {
                    result.recordCurrentThread();
                    return this.manager.getPriorityCalculator().assess(incident);
                }));
            }
            for (int i = 0; i < futures.size(); i++) {
                RescueIncident incident = incidents.get(i);
                try {
                    PriorityLevel level = futures.get(i).get();
                    result.addSuccess(incident.getId() + ": " + level.getLabel() + " ("
                            + incident.getPriorityScore() + ")");
                } catch (ExecutionException e) {
                    result.addFailure(incident.getId() + ": " + causeOf(e));
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            result.addFailure("Batch interrupted.");
        } finally {
            shutdown(pool);
        }
        result.setElapsedMillis(System.currentTimeMillis() - start);
        LOG.info(result.toString());
        return result;
    }

    // ------------------------------------------------------------------ 7c: search teams

    /**
     * Searches suitable teams for several incidents at the same time.
     *
     * @param incidents the incidents (already in the wanted order)
     * @param result    where the thread names and failures are recorded
     * @return the matches for each incident, in the same order as the input
     */
    public Map<RescueIncident, List<TeamMatch>> findMatchesInParallel(List<RescueIncident> incidents,
                                                                      BatchResult result) {
        Map<RescueIncident, List<TeamMatch>> matches = new LinkedHashMap<>();
        ExecutorService pool = createPool();
        List<Future<List<TeamMatch>>> futures = new ArrayList<>();
        try {
            for (RescueIncident incident : incidents) {
                futures.add(pool.submit(() -> {
                    result.recordCurrentThread();
                    return this.manager.findSuitableTeams(incident.getId());
                }));
            }
            for (int i = 0; i < futures.size(); i++) {
                try {
                    matches.put(incidents.get(i), futures.get(i).get());
                } catch (ExecutionException e) {
                    result.addFailure(incidents.get(i).getId() + ": " + causeOf(e));
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            result.addFailure("Search interrupted.");
        } finally {
            shutdown(pool);
        }
        return matches;
    }

    /**
     * Searches suitable teams for every pending incident at the same time (most urgent first).
     *
     * @return one line per incident listing its suitable teams; incidents with none stay pending
     */
    public BatchResult searchTeamsForPending() {
        BatchResult result = new BatchResult("Search teams for pending incidents");
        long start = System.currentTimeMillis();
        Map<RescueIncident, List<TeamMatch>> matches =
                findMatchesInParallel(this.manager.getPendingByPriority(), result);
        for (Map.Entry<RescueIncident, List<TeamMatch>> entry : matches.entrySet()) {
            RescueIncident incident = entry.getKey();
            if (entry.getValue().isEmpty()) {
                result.addFailure(incident.getId() + " (" + incident.getPriorityLevel().getLabel()
                        + "): no suitable team - kept pending");
            } else {
                result.addSuccess(incident.getId() + " (" + incident.getPriorityLevel().getLabel() + "): "
                        + entry.getValue());
            }
        }
        result.setElapsedMillis(System.currentTimeMillis() - start);
        LOG.info(result.toString());
        return result;
    }

    /**
     * Finds teams for all pending incidents in parallel, then assigns them one by one in
     * priority order. Because the most urgent incident is assigned first, it wins when two
     * incidents want the last free slot of the same team; the other tries its next match
     * or stays pending.
     *
     * @param coordinator the coordinator who started the batch
     * @return which incidents were assigned and which stayed pending
     */
    public BatchResult autoAssignPending(RescueCoordinator coordinator) {
        BatchResult result = new BatchResult("Automatic team assignment");
        long start = System.currentTimeMillis();
        Map<RescueIncident, List<TeamMatch>> matches =
                findMatchesInParallel(this.manager.getPendingByPriority(), result);
        for (Map.Entry<RescueIncident, List<TeamMatch>> entry : matches.entrySet()) {
            RescueIncident incident = entry.getKey();
            boolean finished = false; // assigned, or failed with an error that was already recorded
            for (TeamMatch match : entry.getValue()) {
                try {
                    this.manager.assignTeam(incident.getId(), match.getTeam().getId(), coordinator);
                    result.addSuccess(incident.getId() + " (" + incident.getPriorityLevel().getLabel()
                            + ") assigned to " + match.getTeam().getId() + " " + match.getTeam().getName());
                    finished = true;
                    break;
                } catch (TeamUnavailableException e) {
                    // a more urgent incident took the last slot of this team: try the next match
                } catch (RescueSystemException e) {
                    result.addFailure(incident.getId() + ": " + e.getMessage());
                    finished = true;
                    break;
                }
            }
            if (!finished) {
                result.addFailure(incident.getId() + " (" + incident.getPriorityLevel().getLabel()
                        + "): no suitable team available - kept pending");
            }
        }
        result.setElapsedMillis(System.currentTimeMillis() - start);
        LOG.info(result.toString());
        return result;
    }
}
