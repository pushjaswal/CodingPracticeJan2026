package org.example.waymo.previoslyasked;

import java.util.*;

/**
 * Q8: Interval Array Quotients (Waymo Question!)
 *
 * Divide intervals and merge results
 * Key: Handle negative numbers correctly
 */
public class IntervalArrayQuotient {

    public double[][] divideIntervals(int[][] numerators, int[][] denominators) {
        List<double[]> quotients = new ArrayList<>();

        // Compute quotient for each pair of intervals
        for (int[] num : numerators) {
            for (int[] den : denominators) {
                double[] quotient = computeQuotient(num, den);
                quotients.add(quotient);
            }
        }

        // Merge overlapping quotient intervals
        return mergeIntervals(quotients);
    }

    private double[] computeQuotient(int[] num, int[] den) {
        int a = num[0], b = num[1];  // numerator range
        int c = den[0], d = den[1];  // denominator range

        // Compute all 4 corner quotients
        double[] corners = {
                (double) a / c,
                (double) a / d,
                (double) b / c,
                (double) b / d
        };

        // Find min and max
        double min = Double.MAX_VALUE;
        double max = Double.MIN_VALUE;

        for (double val : corners) {
            min = Math.min(min, val);
            max = Math.max(max, val);
        }

        return new double[]{min, max};
    }

    private double[][] mergeIntervals(List<double[]> intervals) {
        if (intervals.isEmpty()) return new double[0][0];

        // Sort by start of interval
        intervals.sort((a, b) -> Double.compare(a[0], b[0]));

        List<double[]> merged = new ArrayList<>();
        double[] current = intervals.get(0);

        for (int i = 1; i < intervals.size(); i++) {
            double[] next = intervals.get(i);

            // Check if overlapping
            if (next[0] <= current[1]) {
                // Merge: extend current interval
                current[1] = Math.max(current[1], next[1]);
            } else {
                // No overlap: add current and start new
                merged.add(current);
                current = next;
            }
        }

        // Add last interval
        merged.add(current);

        // Convert to array
        double[][] result = new double[merged.size()][2];
        for (int i = 0; i < merged.size(); i++) {
            result[i] = merged.get(i);
        }

        return result;
    }

    public static void main(String[] args) {
        IntervalArrayQuotient solution = new IntervalArrayQuotient();

        // Test 1
        System.out.println("=== Test 1 ===");
        int[][] num1 = {{1, 2}};
        int[][] den1 = {{1, 2}};
        double[][] result1 = solution.divideIntervals(num1, den1);
        printResult(result1);
        // Expected: [[0.5, 2.0]]

        // Test 2
        System.out.println("\n=== Test 2 ===");
        int[][] num2 = {{1, 3}, {5, 7}};
        int[][] den2 = {{2, 4}};
        double[][] result2 = solution.divideIntervals(num2, den2);
        printResult(result2);
        // Expected: [[0.25, 3.5]]

        // Test 3
        System.out.println("\n=== Test 3 ===");
        int[][] num3 = {{-2, 2}};
        int[][] den3 = {{1, 1}};
        double[][] result3 = solution.divideIntervals(num3, den3);
        printResult(result3);
        // Expected: [[-2.0, 2.0]]

        // Test 4: Negative denominator
        System.out.println("\n=== Test 4 ===");
        int[][] num4 = {{1, 2}};
        int[][] den4 = {{-2, -1}};
        double[][] result4 = solution.divideIntervals(num4, den4);
        printResult(result4);
        // Expected: [[-2.0, -0.5]]

        // Test 5: Multiple intervals
        System.out.println("\n=== Test 5 ===");
        int[][] num5 = {{1, 2}, {4, 5}};
        int[][] den5 = {{1, 1}, {2, 2}};
        double[][] result5 = solution.divideIntervals(num5, den5);
        printResult(result5);
        // Expected: [[0.5, 5.0]]
    }

    private static void printResult(double[][] intervals) {
        System.out.print("[");
        for (int i = 0; i < intervals.length; i++) {
            System.out.printf("[%.2f, %.2f]", intervals[i][0], intervals[i][1]);
            if (i < intervals.length - 1) System.out.print(", ");
        }
        System.out.println("]");
    }
}
