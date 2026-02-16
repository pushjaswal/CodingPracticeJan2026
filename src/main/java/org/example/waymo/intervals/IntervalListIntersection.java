package org.example.waymo.intervals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class IntervalListIntersection {

    public int[][] intervalIntersection(int[][] firstList, int[][] secondList) {
        if(firstList == null || secondList == null ||
                firstList.length == 0 || secondList.length == 0) return new int[][]{};

        List<int[]> result = new ArrayList<>();
        int i = 0;
        int j = 0;

        while (i < firstList.length && j < secondList.length) {
            int firstStart = firstList[i][0], firstEnd = firstList[i][1];
            int secondStart = secondList[j][0], secondEnd = secondList[j][1];

            if(firstStart <= secondEnd && secondStart <= firstEnd) {
                int start = Math.max(firstStart, secondStart);
                int end = Math.min(firstEnd, secondEnd);
                result.add(new int[]{start, end});
            }

            if(firstEnd < secondEnd) i++;
            else j++;
        }

        return result.toArray(new int[][]{});
    }

    public static void main(String[] args) {
        IntervalListIntersection solution = new IntervalListIntersection();

        // Test 1
        int[][] result1 = solution.intervalIntersection(
                new int[][]{{0,2},{5,10},{13,23},{24,25}},
                new int[][]{{1,5},{8,12},{15,24},{25,26}}
        );
        System.out.println("Test 1: " + Arrays.deepToString(result1));
        // Expected: [[1,2],[5,5],[8,10],[15,23],[24,24],[25,25]]

        // Test 2: Empty second list
        int[][] result2 = solution.intervalIntersection(
                new int[][]{{1,3},{5,9}},
                new int[][]{}
        );
        System.out.println("Test 2: " + Arrays.deepToString(result2));
        // Expected: []

        // Test 3: Single overlap
        int[][] result3 = solution.intervalIntersection(
                new int[][]{{1,7}},
                new int[][]{{3,10}}
        );
        System.out.println("Test 3: " + Arrays.deepToString(result3));
        // Expected: [[3,7]]

        // Test 4: No overlap
        int[][] result4 = solution.intervalIntersection(
                new int[][]{{1,2}},
                new int[][]{{3,4}}
        );
        System.out.println("Test 4: " + Arrays.deepToString(result4));
        // Expected: []

        // Test 5: Complete overlap
        int[][] result5 = solution.intervalIntersection(
                new int[][]{{1,10}},
                new int[][]{{2,3},{4,5}}
        );
        System.out.println("Test 5: " + Arrays.deepToString(result5));
        // Expected: [[2,3],[4,5]]
    }
}
