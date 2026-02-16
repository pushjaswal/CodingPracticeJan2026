package org.example.waymo.dynamicprogramming;

import java.util.Arrays;

public class UniquePaths {

    public int uniquePaths(int m, int n) {
        int[] dp = new int[n];
        Arrays.fill(dp, 1);
        for(int r = 1; r < m; r++) {
            for(int c = 1; c < n; c++) {
                dp[c] = dp[c] + dp[c - 1];
            }
        }
        return dp[n - 1];
    }

    public static void main(String[] args) {
        UniquePaths solution = new UniquePaths();

        System.out.println("Test 1: " + solution.uniquePaths(3, 7));
        // Expected: 28

        System.out.println("Test 2: " + solution.uniquePaths(3, 2));
        // Expected: 3

        System.out.println("Test 3: " + solution.uniquePaths(3, 3));
        // Expected: 6

        System.out.println("Test 4: " + solution.uniquePaths(1, 1));
        // Expected: 1

        System.out.println("Test 5: " + solution.uniquePaths(1, 10));
        // Expected: 1 (only one row)
    }
}
