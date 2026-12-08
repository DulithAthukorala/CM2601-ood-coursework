/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Summary of a batch of tasks that ran on several threads.
 */
package rescue.concurrency;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The outcome of a concurrent batch: which tasks succeeded, which failed (and why),
 * how long it took and which worker threads did the work.
 * Worker threads add their names at the same time, so a thread-safe set is used for them.
 */
public class BatchResult {

    private final String title;
    private final List<String> succeeded;
    private final List<String> failed;
    private final Set<String> threadNames;
    private long elapsedMillis;

    /**
     * @param title what the batch did, e.g. "Process incoming reports"
     */
    public BatchResult(String title) {
        this.title = title;
        this.succeeded = Collections.synchronizedList(new ArrayList<>());
        this.failed = Collections.synchronizedList(new ArrayList<>());
        this.threadNames = ConcurrentHashMap.newKeySet();
    }

    public void addSuccess(String message) {
        this.succeeded.add(message);
    }

    public void addFailure(String message) {
        this.failed.add(message);
    }

    /**
     * Records the name of the thread that is running the current task.
     */
    public void recordCurrentThread() {
        this.threadNames.add(Thread.currentThread().getName());
    }

    public String getTitle() {
        return this.title;
    }

    public List<String> getSucceeded() {
        return new ArrayList<>(this.succeeded);
    }

    public List<String> getFailed() {
        return new ArrayList<>(this.failed);
    }

    /**
     * @return the worker thread names in alphabetical order
     */
    public Set<String> getThreadNames() {
        return new TreeSet<>(this.threadNames);
    }

    public long getElapsedMillis() {
        return this.elapsedMillis;
    }

    public void setElapsedMillis(long elapsedMillis) {
        this.elapsedMillis = elapsedMillis;
    }

    @Override
    public String toString() {
        return this.title + ": " + this.succeeded.size() + " succeeded, " + this.failed.size() + " failed, "
                + this.threadNames.size() + " thread(s), " + this.elapsedMillis + " ms";
    }
}
