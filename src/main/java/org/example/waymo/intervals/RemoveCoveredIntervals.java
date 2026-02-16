package org.example.waymo.intervals;

import java.lang.reflect.Array;
import java.util.Arrays;

public class RemoveCoveredIntervals {

    public int removeCoveredIntervals(int[][] intervals) {
        if(intervals == null || intervals.length == 0) return 0;

        Arrays.sort(intervals, (a, b) -> {
            if(a[0] == b[0]) return b[1] - a[1];
            return a[0] - b[0];
        });

        int maxEnd = intervals[0][1];
        int count = 1;

        for(int i = 1; i < intervals.length; i++) {
            if(intervals[i][1] > maxEnd) {
                count++;
                maxEnd = intervals[i][1];
            }
        }

        return count;
    }

    public static void main(String[] args) {
        RemoveCoveredIntervals solution = new RemoveCoveredIntervals();

        // Test 1
        System.out.println("Test 1: " + solution.removeCoveredIntervals(
                new int[][]{{1,4},{3,6},{2,8}}
        )); // Expected: 2

        // Test 2
        System.out.println("Test 2: " + solution.removeCoveredIntervals(
                new int[][]{{1,4},{2,3}}
        )); // Expected: 1

        // Test 3
        System.out.println("Test 3: " + solution.removeCoveredIntervals(
                new int[][]{{1,2},{1,4},{3,4}}
        )); // Expected: 2

        // Test 4: No covered
        System.out.println("Test 4: " + solution.removeCoveredIntervals(
                new int[][]{{1,2},{3,4},{5,6}}
        )); // Expected: 3

        // Test 5: All same start
        System.out.println("Test 5: " + solution.removeCoveredIntervals(
                new int[][]{{1,5},{1,3},{1,2}}
        )); // Expected: 1
    }
}
