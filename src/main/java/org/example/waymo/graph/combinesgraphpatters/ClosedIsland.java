package org.example.waymo.graph.combinesgraphpatters;

/**
 * Given a 2D grid of 0s (land) and 1s (water):
 * - A closed island is land (0's) completely surrounded by water (1's)
 * - Land touching the boundary is NOT a closed island
 *
 * Count the number of closed islands.
 *
 * Example:
 * Input:
 * 1 1 1 1 1 1 1 0
 * 1 0 0 0 0 1 1 0
 * 1 0 1 0 1 1 1 0
 * 1 0 0 0 0 1 0 1
 * 1 1 1 1 1 1 1 0
 *
 * Output: 2
 *
 * Explanation:
 * - Islands touching boundary (top-right corner) don't count
 * - Only the two fully enclosed land regions count
 */
public class ClosedIsland {

    public int closedIsland(int[][] grid) {

        /*
        1. mark all the boundary land as not a candidate
        2. go through the grid to find all the lands surrounded by water
        */

        if(grid == null || grid.length == 0) return 0;

        int rows = grid.length;
        int cols = grid[0].length;
        boolean[][] visited = new boolean[rows][cols];

        for(int r = 0; r < rows; r++) {
            if(grid[r][0] == 0) dfs(grid, r, 0, rows, cols, visited);
            if(grid[r][cols - 1] == 0) dfs(grid, r, cols - 1, rows, cols, visited);
        }

        for(int c = 0; c < cols; c++) {
            if(grid[0][c] == 0) dfs(grid, 0, c, rows, cols, visited);
            if(grid[rows - 1][c] == 0) dfs(grid, rows - 1, c, rows, cols, visited);
        }

        int surrounded = 0;
        for(int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                if(!visited[r][c] && grid[r][c] == 0) {
                    dfs(grid, r, c, rows, cols, visited);
                    surrounded++;
                }
            }
        }

        return surrounded;
     }

    private void dfs(int[][] grid, int r, int c, int rows, int cols, boolean[][] visited) {

        if(r < 0 || c < 0 || r >= rows || c >= cols ||
                visited[r][c] || grid[r][c] != 0) return;

        visited[r][c] = true;

        dfs(grid, r + 1, c, rows, cols, visited);
        dfs(grid, r - 1, c, rows, cols, visited);
        dfs(grid, r, c + 1, rows, cols, visited);
        dfs(grid, r, c - 1, rows, cols, visited);
    }

    public static void main(String[] args) {
        ClosedIsland closedIsland = new ClosedIsland();

        int[][] grid = {
                {1, 1, 1, 1, 1, 1, 1, 0},
                {1, 0, 0, 0, 0, 1, 1, 0},
                {1, 0, 1, 0, 1, 1, 1, 0},
                {1, 0, 1, 1, 0, 1, 0, 1},
                {1, 1, 1, 1, 1, 1, 1, 0},
        };

        System.out.println(closedIsland.closedIsland(grid));
    }
}