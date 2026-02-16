package org.example.waymo.intervals;

import org.example.waymo.previoslyasked.MergeSchedules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
// Merge Intervals (LC 56)
public class MergeIntervals {

    public int[][] merge(int[][] intervals) {

        if(intervals == null || intervals.length == 0) return new int[][]{};

        Arrays.sort(intervals, Comparator.comparingInt(a -> a[0]));

        List<int[]> result = new ArrayList<>();
        result.add(intervals[0]);

        for(int i = 1; i < intervals.length; i++) {
            int prevEnd = result.getLast()[1];
            int currStart = intervals[i][0], currEnd = intervals[i][1];
            if(currStart <= prevEnd) {
                result.getLast()[1] = Math.max(currEnd, prevEnd);
            } else {
                result.add(new int[]{currStart, currEnd});
            }
        }

        return result.toArray(new int[][]{});
    }

    public static void main(String[] args) {
        MergeIntervals intervals = new MergeIntervals();

        // Test 1
        int[][] result1 = intervals.merge(new int[][]{{1,3},{2,6},{8,10},{15,18}});
        System.out.println("Test 1: " + Arrays.deepToString(result1));
        // Expected: [[1,6],[8,10],[15,18]]

        // Test 2
        int[][] result2 = intervals.merge(new int[][]{{1,4},{4,5}});
        System.out.println("Test 2: " + Arrays.deepToString(result2));
        // Expected: [[1,5]]

        // Test 3
        int[][] result3 = intervals.merge(new int[][]{{1,4},{0,4}});
        System.out.println("Test 3: " + Arrays.deepToString(result3));
        // Expected: [[0,4]]

        // Test 4: Single interval
        int[][] result4 = intervals.merge(new int[][]{{1,4}});
        System.out.println("Test 4: " + Arrays.deepToString(result4));
        // Expected: [[1,4]]

        // Test 5: No overlaps
        int[][] result5 = intervals.merge(new int[][]{{1,2},{3,4},{5,6}});
        System.out.println("Test 5: " + Arrays.deepToString(result5));
        // Expected: [[1,2],[3,4],[5,6]]
    }
}
