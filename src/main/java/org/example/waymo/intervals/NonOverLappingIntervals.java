package org.example.waymo.intervals;

import java.util.Arrays;
import java.util.Comparator;

public class NonOverLappingIntervals {

    public int eraseOverlapIntervals(int[][] intervals) {

        if(intervals == null || intervals.length == 0) return 0;

        Arrays.sort(intervals, Comparator.comparingInt(a -> a[1]));
        int removed = 0;
        int lastEnd = intervals[0][1];

        for(int i = 1; i < intervals.length; i++) {
            if (lastEnd > intervals[i][0]) removed++;
            else lastEnd = intervals[i][1];
        }

        return removed;
    }

    public static void main(String[] args) {
        NonOverLappingIntervals solution = new NonOverLappingIntervals();

        // Test 1
        System.out.println("Test 1: " + solution.eraseOverlapIntervals(
                new int[][]{{1, 2}, {2, 3}, {3, 4}, {1, 3}}
        )); // Expected: 1

        // Test 2: All identical
        System.out.println("Test 2: " + solution.eraseOverlapIntervals(
                new int[][]{{1, 2}, {1, 2}, {1, 2}}
        )); // Expected: 2

        // Test 3: No overlaps
        System.out.println("Test 3: " + solution.eraseOverlapIntervals(
                new int[][]{{1, 2}, {2, 3}}
        )); // Expected: 0

        // Test 4: One long interval
        System.out.println("Test 4: " + solution.eraseOverlapIntervals(
                new int[][]{{1, 100}, {11, 22}, {1, 11}, {2, 12}}
        )); // Expected: 2

        // Test 5: Single interval
        System.out.println("Test 5: " + solution.eraseOverlapIntervals(
                new int[][]{{1, 2}}
        )); // Expected: 0
    }
}
