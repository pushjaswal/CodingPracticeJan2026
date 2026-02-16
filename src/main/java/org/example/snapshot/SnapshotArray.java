package org.example.snapshot;

import java.util.ArrayList;
import java.util.List;

public class SnapshotArray {

    // Array of Lists. Each list stores [snap_id, value] entries.
    // Using int[] for memory efficiency instead of a class Entry object, 
    // though a class would be cleaner. 
    // Data layout: list.get(i) = {snap_id, value}
    private final List<int[]>[] history;
    private int snapId;

    public SnapshotArray(int length) {
        this.history = new List[length];
        this.snapId = 0;

        // Initialize lists and adding the default value (0) for snap_id 0
        for (int i = 0; i < length; i++) {
            history[i] = new ArrayList<>();
            history[i].add(new int[]{0, 0});
        }
    }

    public void set(int index, int val) {
        List<int[]> list = history[index];
        int[] lastEntry = list.get(list.size() - 1);

        // If the current entry is for the same snap_id, overwrite it.
        // Otherwise, append a new entry.
        if (lastEntry[0] == snapId) {
            lastEntry[1] = val;
        } else {
            list.add(new int[]{snapId, val});
        }
    }

    public int snap() {
        return snapId++;
    }

    public int get(int index, int snap_id) {
        List<int[]> list = history[index];
        // Binary Search for the largest snap_id <= requested/snap_id
        // This is the "Floor" operation.

        int low = 0;
        int high = list.size() - 1;
        int resultIndex = -1;

        while (low <= high) {
            int mid = low + (high - low) / 2;
            if (list.get(mid)[0] <= snap_id) {
                resultIndex = mid;
                low = mid + 1; // Try to find a larger valid snap_id
            } else {
                high = mid - 1;
            }
        }

        // resultIndex should never be -1 because we initialized with {0, 0}
        return list.get(resultIndex)[1];
    }
}
