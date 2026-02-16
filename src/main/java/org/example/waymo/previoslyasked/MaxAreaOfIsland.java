package org.example.waymo.previoslyasked;

/**
 * Q19 / LC 695: Max Area of Island (Waymo Question!)
 *
 * DFS on grid - count area of each island
 * Pattern: Same as Number of Islands but track area
 */
public class MaxAreaOfIsland {

    public int maxAreaOfIsland(int[][] grid) {
        if (grid == null || grid.length == 0) return 0;

        int m = grid.length;
        int n = grid[0].length;
        int maxArea = 0;

        for (int r = 0; r < m; r++) {
            for (int c = 0; c < n; c++) {
                if (grid[r][c] == 1) {
                    int area = dfs(grid, r, c);
                    maxArea = Math.max(maxArea, area);
                }
            }
        }

        return maxArea;
    }

    private int dfs(int[][] grid, int r, int c) {
        // Boundary check
        if (r < 0 || r >= grid.length || c < 0 || c >= grid[0].length) {
            return 0;
        }

        // Water or already visited
        if (grid[r][c] == 0) {
            return 0;
        }

        // Mark as visited
        grid[r][c] = 0;

        // Count this cell + all connected cells
        int area = 1;
        area += dfs(grid, r - 1, c);  // up
        area += dfs(grid, r + 1, c);  // down
        area += dfs(grid, r, c - 1);  // left
        area += dfs(grid, r, c + 1);  // right

        return area;
    }

    public static void main(String[] args) {
        MaxAreaOfIsland solution = new MaxAreaOfIsland();

        // Test 1
        int[][] grid1 = {
                {0,0,1,0,0,0,0,1,0,0,0,0,0},
                {0,0,0,0,0,0,0,1,1,1,0,0,0},
                {0,1,1,0,1,0,0,0,0,0,0,0,0},
                {0,1,0,0,1,1,0,0,1,0,1,0,0},
                {0,1,0,0,1,1,0,0,1,1,1,0,0},
                {0,0,0,0,0,0,0,0,0,0,1,0,0},
                {0,0,0,0,0,0,0,1,1,1,0,0,0},
                {0,0,0,0,0,0,0,1,1,0,0,0,0}
        };
        System.out.println("Test 1: " + solution.maxAreaOfIsland(grid1));
        // Expected: 6

        // Test 2
        int[][] grid2 = {{0,0,0,0,0,0,0,0}};
        System.out.println("Test 2: " + solution.maxAreaOfIsland(grid2));
        // Expected: 0

        // Test 3
        int[][] grid3 = {{1,1},{1,1}};
        System.out.println("Test 3: " + solution.maxAreaOfIsland(grid3));
        // Expected: 4

        // Test 4
        int[][] grid4 = {
                {1,1,0,0},
                {1,0,0,1},
                {0,0,1,1}
        };
        System.out.println("Test 4: " + solution.maxAreaOfIsland(grid4));
        // Expected: 3

        // Test 5 - Single cell island
        int[][] grid5 = {{1}};
        System.out.println("Test 5: " + solution.maxAreaOfIsland(grid5));
        // Expected: 1
    }
}
