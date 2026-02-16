package org.example.waymo.previoslyasked;

import java.util.*;

public class PathFinder {
    public void solve(int[][] grid) {
        int m = grid.length;
        int n = grid[0].length;
        int[][] dp = new int[m][n];
        // To reconstruct path, store where we came from: 0 for Top, 1 for Left
        int[][] parent = new int[m][n];

        dp[0][0] = grid[0][0];

        // Fill first column
        for (int i = 1; i < m; i++) {
            dp[i][0] = Math.max(dp[i - 1][0], grid[i][0]);
            parent[i][0] = 0; // Came from Top
        }

        // Fill first row
        for (int j = 1; j < n; j++) {
            dp[0][j] = Math.max(dp[0][j - 1], grid[0][j]);
            parent[0][j] = 1; // Came from Left
        }

        // Fill rest of the grid
        for (int i = 1; i < m; i++) {
            for (int j = 1; j < n; j++) {
                int fromTop = dp[i - 1][j];
                int fromLeft = dp[i][j - 1];

                if (fromTop < fromLeft) {
                    dp[i][j] = Math.max(grid[i][j], fromTop);
                    parent[i][j] = 0;
                } else {
                    dp[i][j] = Math.max(grid[i][j], fromLeft);
                    parent[i][j] = 1;
                }
            }
        }

        System.out.println("Min-Max Value: " + dp[m - 1][n - 1]);
        printPath(grid, parent);
    }

    private void printPath(int[][] grid, int[][] parent) {
        int r = grid.length - 1;
        int c = grid[0].length - 1;
        List<String> path = new ArrayList<>();

        while (r >= 0 && c >= 0) {
            path.add("(" + r + "," + c + ") Value: " + grid[r][c]);
            if (r == 0 && c == 0) break;

            if (parent[r][c] == 0) r--;
            else c--;
        }
        Collections.reverse(path);
        System.out.println("Path: " + String.join(" -> ", path));
    }
}
