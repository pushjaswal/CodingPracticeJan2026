package org.example.openai.coding.snapshot;

import java.util.ArrayList;
import java.util.List;

public class SnapshotArray {

    /**
     * core difference 1: We use an Array Index, not a String Key. We can use a
     * List<Entry>[] array.
     */
    private final List<Entry>[] array;

    /**
     * core difference 2: Global version counter.
     */
    private int currentSnapId = 0;

    private static class Entry {

        int snapId;
        int value;

        Entry(int snapId, int value) {
            this.snapId = snapId;
            this.value = value;
        }
    }

    @SuppressWarnings("unchecked")
    public SnapshotArray(int length) {
        this.array = new List[length];
        for (int i = 0; i < length; i++) {
            array[i] = new ArrayList<>();
            // Initialize with 0 at snapId 0 (Requirement)
            array[i].add(new Entry(0, 0));
        }
    }

    public void set(int index, int val) {
        // TODO: Handle "Same Snapshot Overwrite" logic?
        // Otherwise just append.
    }

    public int snap() {
        return currentSnapId++;
    }

    public int get(int index, int snap_id) {
        // TODO: Binary Search (Exactly the same as TimeBasedKVStore)
        return 0;
    }
}
