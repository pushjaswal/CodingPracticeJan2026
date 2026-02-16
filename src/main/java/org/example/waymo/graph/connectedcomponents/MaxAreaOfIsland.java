package org.example.waymo.graph.connectedcomponents;


/**
 * Given a grid of 0s and 1s, find the MAXIMUM AREA of an island.
 * Area = number of 1s in the island.
 * Return 0 if no islands exist.
 *
 * Example:
 * 0 0 1 0 0
 * 0 1 1 1 0
 * 0 1 0 1 0
 * 1 1 0 0 0
 *
 * Islands:
 * - Top-right: area = 5 (one connected group)
 * - Bottom-left: area = 2
 *
 * Answer: 5 (the maximum)
 */
public class MaxAreaOfIsland {

    public int maxAreaOfIsland(int[][] grid) {

        if(grid == null || grid.length == 0) return 0;

        int rows = grid.length;
        int cols = grid[0].length;

        int maxArea = 0;
        for(int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                if(grid[r][c] == 1) {
                    maxArea = Math.max(maxArea, dfs(grid, r, c, rows, cols));
                }
            }
        }
        return maxArea;
    }

    private int dfs(int[][] grid, int r, int c, int rows, int cols) {

        if(r < 0 || c < 0 || r >= rows || c >= cols) return 0;
        if(grid[r][c] == 0) return 0;

        grid[r][c] = 0;

        int up = dfs(grid, r - 1, c, rows, cols);
        int down = dfs(grid, r + 1, c, rows, cols);
        int left = dfs(grid, r, c - 1 , rows, cols);
        int right = dfs(grid, r, c + 1, rows, cols);

        return 1 + up + down + left + right;
    }

    public static void main(String[] args) {
        MaxAreaOfIsland maxAreaOfIsland = new MaxAreaOfIsland();

        int[][] islands = {
                {0, 0, 0, 1, 0, 0, 0, 0},
                {0, 0, 1, 1, 1, 0, 0, 0},
                {0, 0, 1, 0, 1, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0},
                {1, 1, 0, 0, 0, 0, 0, 0}
        };

        System.out.println(maxAreaOfIsland.maxAreaOfIsland(islands));
    }
}
