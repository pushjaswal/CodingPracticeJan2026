package org.example.waymo.intervals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 *
 */

public class InsertInterval {

    public int[][] insert(int[][] intervals, int[] newInterval) {

        if(intervals == null || intervals.length == 0) return new int[][]{newInterval};

        if(newInterval == null || newInterval.length < 2) return intervals;

        int i = 0;
        List<int[]> result = new ArrayList<>();

        while (i < intervals.length && intervals[i][1] < newInterval[0]) {
            result.add(intervals[i]);
            i++;
        }

        while (i < intervals.length && intervals[i][0] <= newInterval[1]) {
            newInterval[0] = Math.min(intervals[i][0], newInterval[0]);
            newInterval[1] = Math.max(intervals[i][1], newInterval[1]);
            i++;
        }
        result.add(newInterval);

        while (i < intervals.length) {
            result.add(intervals[i++]);
        }

        return result.toArray(new int[][]{});
    }

    public static void main(String[] args) {
        InsertInterval insertInterval = new InsertInterval();

        InsertInterval solution = new InsertInterval();

        // Test 1
        int[][] result1 = solution.insert(
                new int[][]{{1,3},{6,9}},
                new int[]{2,5}
        );
        System.out.println("Test 1: " + Arrays.deepToString(result1));
        // Expected: [[1,5],[6,9]]

        // Test 2
        int[][] result2 = solution.insert(
                new int[][]{{1,2},{3,5},{6,7},{8,10},{12,16}},
                new int[]{4,8}
        );
        System.out.println("Test 2: " + Arrays.deepToString(result2));
        // Expected: [[1,2],[3,10],[12,16]]

        // Test 3: newInterval inside existing
        int[][] result3 = solution.insert(
                new int[][]{{1,5}},
                new int[]{2,3}
        );
        System.out.println("Test 3: " + Arrays.deepToString(result3));
        // Expected: [[1,5]]

        // Test 4: No overlap, insert after
        int[][] result4 = solution.insert(
                new int[][]{{1,5}},
                new int[]{6,8}
        );
        System.out.println("Test 4: " + Arrays.deepToString(result4));
        // Expected: [[1,5],[6,8]]

        // Test 5: Empty array
        int[][] result5 = solution.insert(
                new int[][]{},
                new int[]{5,7}
        );
        System.out.println("Test 5: " + Arrays.deepToString(result5));
        // Expected: [[5,7]]

        // Test 6: Insert at beginning
        int[][] result6 = solution.insert(
                new int[][]{{3,5},{6,9}},
                new int[]{1,2}
        );
        System.out.println("Test 6: " + Arrays.deepToString(result6));
        // Expected: [[1,2],[3,5],[6,9]]
    }

}
