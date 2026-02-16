package org.example.waymo.intervals;

import java.util.Arrays;
import java.util.Comparator;

public class MinimumArrowsToBurstBalloons {

    public int findMinArrowShots(int[][] points) {

        if(points == null || points.length == 0) return 0;

        Arrays.sort(points, (a, b) -> Integer.compare(a[1], b[1]));

        int count = 1;
        int currMax = points[0][1];

        for(int i = 1; i < points.length; i++) {
            if(points[i][0] > currMax) {
                count++;
                currMax = points[i][1];
            }
        }

        return count;

    }

    public static void main(String[] args) {
        MinimumArrowsToBurstBalloons solution = new MinimumArrowsToBurstBalloons();

        // Test 1
        System.out.println("Test 1: " + solution.findMinArrowShots(
                new int[][]{{10,16},{2,8},{1,6},{7,12}}
        )); // Expected: 2

        // Test 2: All separate
        System.out.println("Test 2: " + solution.findMinArrowShots(
                new int[][]{{1,2},{3,4},{5,6},{7,8}}
        )); // Expected: 4

        // Test 3: All overlap
        System.out.println("Test 3: " + solution.findMinArrowShots(
                new int[][]{{1,2},{2,3},{3,4},{4,5}}
        )); // Expected: 2

        // Test 4: Single balloon
        System.out.println("Test 4: " + solution.findMinArrowShots(
                new int[][]{{1,2}}
        )); // Expected: 1

        // Test 5: Large numbers (overflow test!)
        System.out.println("Test 5: " + solution.findMinArrowShots(
                new int[][]{{-2147483646,-2147483645},{2147483646,2147483647}}
        )); // Expected: 2
    }

}
