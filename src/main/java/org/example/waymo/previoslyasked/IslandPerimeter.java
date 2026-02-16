package org.example.waymo.previoslyasked;

/**
 * Q18 / LC 463: Island Perimeter (Waymo Question!)
 *
 * Grid traversal - count edges touching water/boundary
 * Simple iteration approach
 */
public class IslandPerimeter {

    public int islandPerimeter(int[][] grid) {
        if (grid == null || grid.length == 0) return 0;

        int m = grid.length;
        int n = grid[0].length;
        int perimeter = 0;

        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        for (int r = 0; r < m; r++) {
            for (int c = 0; c < n; c++) {
                if (grid[r][c] == 1) {
                    // Check all 4 neighbors
                    for (int[] dir : dirs) {
                        int nr = r + dir[0];
                        int nc = c + dir[1];

                        // If neighbor is water or out-of-bounds, add edge
                        if (nr < 0 || nr >= m || nc < 0 || nc >= n || grid[nr][nc] == 0) {
                            perimeter++;
                        }
                    }
                }
            }
        }

        return perimeter;
    }

    public static void main(String[] args) {
        IslandPerimeter solution = new IslandPerimeter();

        // Test 1
        int[][] grid1 = {
                {0,1,0,0},
                {1,1,1,0},
                {0,1,0,0},
                {1,1,0,0}
        };
        System.out.println("Test 1: " + solution.islandPerimeter(grid1));
        // Expected: 16

        // Test 2
        int[][] grid2 = {{1}};
        System.out.println("Test 2: " + solution.islandPerimeter(grid2));
        // Expected: 4

        // Test 3
        int[][] grid3 = {{1,0}};
        System.out.println("Test 3: " + solution.islandPerimeter(grid3));
        // Expected: 4

        // Test 4
        int[][] grid4 = {
                {1,1},
                {1,1}
        };
        System.out.println("Test 4: " + solution.islandPerimeter(grid4));
        // Expected: 8
    }
}
