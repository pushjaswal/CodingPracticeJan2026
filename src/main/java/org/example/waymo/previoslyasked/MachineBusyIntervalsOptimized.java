package org.example.waymo.previoslyasked;


import java.util.*;

/**
 * Q4: Machine Busy Intervals - OPTIMIZED with TreeMap
 *
 * TreeMap enables true O(log n) binary search
 * Key = interval start, Value = interval end
 */
public class MachineBusyIntervalsOptimized {

    // TreeMap: start time -> end time
    // Automatically sorted by start time
    private TreeMap<Integer, Integer> intervals;

    public MachineBusyIntervalsOptimized() {
        intervals = new TreeMap<>();
    }

    public void addJob(int start, int end) {
        // Find all overlapping intervals
        List<Integer> toRemove = new ArrayList<>();

        int mergedStart = start;
        int mergedEnd = end;

        // Check intervals that could overlap
        // An interval [s, e] overlaps with [start, end] if s <= end
        for (Map.Entry<Integer, Integer> entry : intervals.headMap(end + 1).entrySet()) {
            int s = entry.getKey();
            int e = entry.getValue();

            // Check if actually overlaps
            if (e >= start) {
                // Overlaps! Merge it
                mergedStart = Math.min(mergedStart, s);
                mergedEnd = Math.max(mergedEnd, e);
                toRemove.add(s);
            }
        }

        // Remove merged intervals
        for (int s : toRemove) {
            intervals.remove(s);
        }

        // Add merged interval
        intervals.put(mergedStart, mergedEnd);
    }

    public boolean isBusy(int time) {
        // Find largest interval start <= time
        Map.Entry<Integer, Integer> floor = intervals.floorEntry(time);

        if (floor == null) {
            return false;  // No interval starts at or before time
        }

        // Check if time is within this interval
        return time <= floor.getValue();
    }

    public int nextFree(int time) {
        // Find largest interval start <= time
        Map.Entry<Integer, Integer> floor = intervals.floorEntry(time);

        // Check if time is in floor interval
        if (floor != null && time <= floor.getValue()) {
            // Time is busy, return after this interval ends
            return floor.getValue() + 1;
        }

        // Time is not in any interval, return time
        return time;
    }

    // Helper to print intervals
    public void printIntervals() {
        System.out.print("Merged intervals: ");
        for (Map.Entry<Integer, Integer> entry : intervals.entrySet()) {
            System.out.print("[" + entry.getKey() + "," + entry.getValue() + "] ");
        }
        System.out.println();
    }

    public static void main(String[] args) {
        // Test 1
        System.out.println("=== Test 1 ===");
        MachineBusyIntervalsOptimized machine1 = new MachineBusyIntervalsOptimized();

        machine1.addJob(1, 5);
        machine1.addJob(3, 8);
        machine1.addJob(10, 12);
        machine1.printIntervals();
        // Expected: [1,8] [10,12]

        System.out.println("isBusy(4): " + machine1.isBusy(4));    // true
        System.out.println("isBusy(9): " + machine1.isBusy(9));    // false
        System.out.println("isBusy(11): " + machine1.isBusy(11));  // true

        System.out.println("nextFree(0): " + machine1.nextFree(0));   // 0
        System.out.println("nextFree(4): " + machine1.nextFree(4));   // 9
        System.out.println("nextFree(7): " + machine1.nextFree(7));   // 9
        System.out.println("nextFree(10): " + machine1.nextFree(10)); // 13

        // Test 2
        System.out.println("\n=== Test 2 ===");
        MachineBusyIntervalsOptimized machine2 = new MachineBusyIntervalsOptimized();

        machine2.addJob(1, 3);
        machine2.addJob(5, 7);
        machine2.addJob(9, 11);
        machine2.printIntervals();
        // Expected: [1,3] [5,7] [9,11]

        System.out.println("isBusy(2): " + machine2.isBusy(2));    // true
        System.out.println("isBusy(4): " + machine2.isBusy(4));    // false
        System.out.println("isBusy(6): " + machine2.isBusy(6));    // true

        System.out.println("nextFree(2): " + machine2.nextFree(2));   // 4
        System.out.println("nextFree(6): " + machine2.nextFree(6));   // 8
        System.out.println("nextFree(10): " + machine2.nextFree(10)); // 12

        // Test 3
        System.out.println("\n=== Test 3 ===");
        MachineBusyIntervalsOptimized machine3 = new MachineBusyIntervalsOptimized();

        machine3.addJob(1, 10);
        machine3.addJob(2, 5);
        machine3.addJob(3, 15);
        machine3.printIntervals();
        // Expected: [1,15]

        System.out.println("isBusy(7): " + machine3.isBusy(7));    // true
        System.out.println("isBusy(14): " + machine3.isBusy(14));  // true
        System.out.println("isBusy(16): " + machine3.isBusy(16));  // false

        System.out.println("nextFree(5): " + machine3.nextFree(5));   // 16
        System.out.println("nextFree(14): " + machine3.nextFree(14)); // 16
    }
}
