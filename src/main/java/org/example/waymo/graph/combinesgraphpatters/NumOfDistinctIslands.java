package org.example.waymo.graph.combinesgraphpatters;

import java.util.HashSet;
import java.util.Set;

/**
 * Given a grid of 0s and 1s, count the number of DISTINCT islands.
 *
 * Two islands are considered the SAME if one can be translated
 * (shifted) to match the other.
 *
 * Example 1:
 * 1 1 0 0 0
 * 1 1 0 0 0
 * 0 0 0 1 1
 * 0 0 0 1 1
 *
 * Output: 1
 * (Both islands have the same shape)
 *
 * Example 2:
 * 1 1 0 1 1
 * 1 0 0 0 0
 * 0 0 0 0 1
 * 1 1 0 1 1
 *
 * Output: 3
 * (Three different shapes)
 */
public class NumOfDistinctIslands {

    public int numDistinctIslands(int[][] grid) {

        if(grid == null || grid.length == 0) return 0;

        int rows = grid.length;
        int cols = grid[0].length;

        Set<String> set = new HashSet<>();

        for(int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                if(grid[r][c] == 1)  {
                    StringBuilder path = new StringBuilder();
                    dfs(grid, r, c, rows, cols, path, "S");
                    set.add(path.toString());
                }
            }
        }

        return set.size();

    }

    private void dfs(int[][] grid, int r, int c, int rows,
                     int cols, StringBuilder path, String direction) {

        if(r < 0 || c < 0 || r >= rows || c >= cols || grid[r][c] != 1) return;

        grid[r][c] = 0;
        path.append(direction);

        dfs(grid, r + 1, c, rows, cols, path, "D");
        dfs(grid, r - 1, c, rows, cols, path, "U");
        dfs(grid, r, c + 1, rows, cols, path, "R");
        dfs(grid, r, c - 1, rows, cols, path, "L");

        path.append("B");
    }

    public static void main(String[] args) {

        NumOfDistinctIslands numOfDistinctIslands = new NumOfDistinctIslands();

        int[][] grid1 = {
                {1,1,0,0,0},
                {1,1,0,0,0},
                {0,0,0,1,1},
                {0,0,0,1,1}
        };
        // Expected: 1 (two identical 2x2 squares)

        int[][] grid2 = {
                {1,1,0,1,1},
                {1,0,0,0,0},
                {0,0,0,0,1},
                {1,1,0,1,1}
        };
        // Expected: 3

        System.out.println(numOfDistinctIslands.numDistinctIslands(grid1));
        System.out.println(numOfDistinctIslands.numDistinctIslands(grid2));
    }

}
