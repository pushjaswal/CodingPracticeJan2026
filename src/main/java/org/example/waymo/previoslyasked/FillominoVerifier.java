package org.example.waymo.previoslyasked;

public class FillominoVerifier {
    public boolean isValid(int[][] grid) {
        int rows = grid.length;
        int cols = grid[0].length;
        boolean[][] visited = new boolean[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!visited[r][c]) {
                    int targetValue = grid[r][c];
                    // Count the size of the current contiguous group
                    int groupSize = countGroup(grid, visited, r, c, targetValue);

                    // Rule: The size of the group must match the number in the cells
                    if (groupSize != targetValue) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private int countGroup(int[][] grid, boolean[][] visited, int r, int c, int val) {
        // Boundary and value checks
        if (r < 0 || r >= grid.length || c < 0 || c >= grid[0].length ||
                visited[r][c] || grid[r][c] != val) {
            return 0;
        }

        visited[r][c] = true;
        int count = 1;

        // Explore all 4 orthogonal directions
        count += countGroup(grid, visited, r + 1, c, val);
        count += countGroup(grid, visited, r - 1, c, val);
        count += countGroup(grid, visited, r, c + 1, val);
        count += countGroup(grid, visited, r, c - 1, val);

        return count;
    }
}
