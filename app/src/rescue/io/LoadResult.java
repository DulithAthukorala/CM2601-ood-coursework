/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * The outcome of loading a CSV file: loaded objects and rejected rows.
 */
package rescue.io;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of loading a CSV file. Invalid rows do not stop the load; they are skipped
 * and their error messages (with line numbers) are collected here.
 *
 * @param <T> the type of object loaded (generic class)
 */
public class LoadResult<T> {

    private final List<T> items;
    private final List<String> errors;

    public LoadResult() {
        this.items = new ArrayList<>();
        this.errors = new ArrayList<>();
    }

    public void addItem(T item) {
        this.items.add(item);
    }

    public void addError(String message) {
        this.errors.add(message);
    }

    public List<T> getItems() {
        return Collections.unmodifiableList(this.items);
    }

    public List<String> getErrors() {
        return Collections.unmodifiableList(this.errors);
    }

    public int getLoadedCount() {
        return this.items.size();
    }

    public int getRejectedCount() {
        return this.errors.size();
    }

    @Override
    public String toString() {
        return getLoadedCount() + " loaded, " + getRejectedCount() + " rejected";
    }
}
