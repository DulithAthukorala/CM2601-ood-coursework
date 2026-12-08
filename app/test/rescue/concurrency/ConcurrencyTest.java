/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Concurrency tests (brief Feature 7): thread safety of IDs, assignment and batches.
 */
package rescue.concurrency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import rescue.TestData;
import rescue.exception.TeamUnavailableException;
import rescue.io.CsvRow;
import rescue.model.AnimalCategory;
import rescue.model.AnimalCondition;
import rescue.model.EnvironmentType;
import rescue.model.IncidentStatus;
import rescue.model.Location;
import rescue.model.RescueIncident;
import rescue.service.IncidentManager;
import rescue.service.TeamRegistry;

class ConcurrencyTest {

    private TeamRegistry registry;
    private IncidentManager manager;

    @BeforeEach
    void setUp() throws Exception {
        this.registry = new TeamRegistry();
        this.manager = new IncidentManager(this.registry);
    }

    @Test
    @DisplayName("CT-01 200 reports from 8 threads at once all get unique IDs and are all stored")
    void concurrentReportsGetUniqueIds() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> futures = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            futures.add(pool.submit(() -> {
                start.await(); // release all threads together to maximise contention
                return this.manager.reportIncident(AnimalCategory.BIRD, "Pigeon", AnimalCondition.INJURED,
                        new Location("Street", EnvironmentType.ROAD), TestData.reporter()).getId();
            }));
        }
        start.countDown();
        Set<String> ids = new HashSet<>();
        for (Future<String> future : futures) {
            ids.add(future.get());
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(200, ids.size());
        assertEquals(200, this.manager.size());
        assertEquals("INC-0201", this.manager.generateIncidentId());
    }

    @Test
    @DisplayName("CT-02 50 threads competing for a team with capacity 2: exactly 2 assignments succeed")
    void assignmentNeverExceedsCapacity() throws Exception {
        this.registry.registerTeam(TestData.birdTeam("T01", 2));
        for (int i = 1; i <= 50; i++) {
            this.manager.addIncident(TestData.simpleBird(String.format("INC-%04d", i)));
        }
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        for (int i = 1; i <= 50; i++) {
            String id = String.format("INC-%04d", i);
            pool.submit(() -> {
                try {
                    start.await();
                    this.manager.assignTeam(id, "T01", null);
                    succeeded.incrementAndGet();
                } catch (TeamUnavailableException e) {
                    rejected.incrementAndGet();
                } catch (Exception e) {
                    Thread.currentThread().interrupt();
                }
                return null;
            });
        }
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(2, succeeded.get());
        assertEquals(48, rejected.get());
        assertEquals(2, this.registry.getTeam("T01").getWorkload());
    }

    @Test
    @DisplayName("CT-03 Batch of incoming reports: valid rows are created, bad rows fail without stopping the rest")
    void batchWithBadRows() {
        List<CsvRow> rows = new ArrayList<>();
        String good = "BIRD,Gull,INJURED,Harbour,WATER,1,YES,NET,Ann,07700 900001,";
        for (int i = 0; i < 10; i++) {
            rows.add(new CsvRow("incoming.csv", i + 2, good));
        }
        rows.add(new CsvRow("incoming.csv", 12, "DRAGON,X,INJURED,Castle,ROAD,1,NO,,Ann,07700 900001,"));
        rows.add(new CsvRow("incoming.csv", 13, "BIRD,Gull,INJURED,,WATER,1,YES,,Ann,07700 900001,"));
        rows.add(new CsvRow("incoming.csv", 14, "BIRD,Gull,INJURED,Harbour,WATER,many,YES,,Ann,07700 900001,"));
        BatchResult result = new ConcurrentProcessor(this.manager, 4).processIncomingReports(rows);
        assertEquals(10, result.getSucceeded().size());
        assertEquals(3, result.getFailed().size());
        assertTrue(result.getFailed().get(0).startsWith("incoming.csv line 12"));
        assertEquals(10, this.manager.size());
        assertTrue(result.getThreadNames().size() >= 1 && result.getThreadNames().size() <= 4);
    }

    @Test
    @DisplayName("CT-04 Auto-assignment gives a contested team slot to the higher-priority incident")
    void higherPriorityWinsContestedSlot() throws Exception {
        this.registry.registerTeam(TestData.birdTeam("T01", 1));
        RescueIncident minor = this.manager.reportIncident(AnimalCategory.BIRD, "Pigeon", AnimalCondition.DISPLACED,
                new Location("Park", EnvironmentType.PARK), TestData.reporter());
        RescueIncident urgent = this.manager.reportIncident(AnimalCategory.BIRD, "Swan", AnimalCondition.INJURED,
                new Location("Road", EnvironmentType.PARK), 3, true, null, TestData.reporter());
        BatchResult result = new ConcurrentProcessor(this.manager, 4).autoAssignPending(null);
        assertEquals(IncidentStatus.ASSIGNED, urgent.getStatus());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, minor.getStatus());
        assertEquals(1, result.getSucceeded().size());
        assertTrue(result.getFailed().get(0).contains("kept pending"));
    }

    @Test
    @DisplayName("CT-05 Priorities and team searches for many incidents run in parallel with correct results")
    void parallelPrioritiesAndSearch() throws Exception {
        this.registry.registerTeam(TestData.birdTeam("T01", 3));
        List<RescueIncident> incidents = new ArrayList<>();
        for (int i = 1; i <= 40; i++) {
            RescueIncident incident = TestData.simpleBird(String.format("INC-%04d", i));
            this.manager.addIncident(incident);
            incidents.add(incident);
        }
        ConcurrentProcessor processor = new ConcurrentProcessor(this.manager, 4);
        BatchResult priorities = processor.recalculatePriorities(incidents);
        assertEquals(40, priorities.getSucceeded().size());
        for (RescueIncident incident : incidents) {
            assertEquals(47, incident.getPriorityScore());
        }
        BatchResult search = processor.searchTeamsForPending();
        assertEquals(40, search.getSucceeded().size());
        assertTrue(search.getSucceeded().get(0).contains("T01"));
    }
}
