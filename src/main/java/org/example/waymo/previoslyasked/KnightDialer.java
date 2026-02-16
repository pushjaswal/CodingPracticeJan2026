package org.example.waymo.previoslyasked;

import java.util.Arrays;

public class KnightDialer {
    public int knightDialer(int n) {
        if (n == 1) return 10;

        long MOD = 1_000_000_007;

        // MOVES[i] contains all digits a knight can reach from digit i
        int[][] MOVES = {
                {4, 6},      // 0
                {6, 8},      // 1
                {7, 9},      // 2
                {4, 8},      // 3
                {3, 9, 0},   // 4
                {},          // 5
                {1, 7, 0},   // 6
                {2, 6},      // 7
                {1, 3},      // 8
                {2, 4}       // 9
        };

        // dp[i] stores the number of sequences of current length ending at digit i
        long[] dp = new long[10];
        Arrays.fill(dp, 1);

        // Perform n - 1 jumps
        for (int jump = 1; jump < n; jump++) {
            long[] nextDp = new long[10];
            for (int digit = 0; digit < 10; digit++) {
                for (int neighbor : MOVES[digit]) {
                    nextDp[neighbor] = (nextDp[neighbor] + dp[digit]) % MOD;
                }
            }
            dp = nextDp;
        }

        // Calculate total distinct numbers
        long total = 0;
        for (long count : dp) {
            total = (total + count) % MOD;
        }

        return (int) total;
    }
}
