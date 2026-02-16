package org.example.waymo;

import java.util.*;

public class LakeCounter {

    /**
     * Counts the number of lakes in the island containing the given coordinate.
     *
     * @param image 2D array where "green" = land, "blue" = water
     * @param coord [row, col] coordinate on a green pixel
     * @return number of lakes in that island
     */
    public int countLakes(String[][] image, int[] coord) {
        if (image == null || image.length == 0 || image[0].length == 0) {
            return 0;
        }

        int rows = image.length;
        int cols = image[0].length;
        int r = coord[0];
        int c = coord[1];

        // Validate starting coordinate is land
        if (r < 0 || r >= rows || c < 0 || c >= cols ||
                !image[r][c].equals("green")) {
            return 0;
        }

        // Step 1: Find all land cells that belong to this island
        boolean[][] island = new boolean[rows][cols];
        markIsland(image, island, r, c, rows, cols);

        // Step 2: Count water regions that are completely enclosed by this island
        boolean[][] visited = new boolean[rows][cols];
        int lakeCount = 0;

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                // Found unvisited water pixel within our island's bounding region
                if (image[i][j].equals("blue") && !visited[i][j]) {
                    if (isEnclosedLake(image, visited, island, i, j, rows, cols)) {
                        lakeCount++;
                    }
                }
            }
        }

        return lakeCount;
    }

    /**
     * Marks all land cells connected to the starting position as part of the island
     */
    private void markIsland(String[][] image, boolean[][] island,
                            int row, int col, int rows, int cols) {
        if (row < 0 || row >= rows || col < 0 || col >= cols ||
                island[row][col] || !image[row][col].equals("green")) {
            return;
        }

        island[row][col] = true;

        // Explore 4 directions
        markIsland(image, island, row - 1, col, rows, cols);
        markIsland(image, island, row + 1, col, rows, cols);
        markIsland(image, island, row, col - 1, rows, cols);
        markIsland(image, island, row, col + 1, rows, cols);
    }

    /**
     * Checks if a water region is completely surrounded by the island's land.
     * A lake must be enclosed - it cannot touch the grid boundary or connect to external water.
     */
    private boolean isEnclosedLake(String[][] image, boolean[][] visited,
                                   boolean[][] island, int startRow, int startCol,
                                   int rows, int cols) {
        Queue<int[]> queue = new LinkedList<>();
        queue.offer(new int[]{startRow, startCol});
        visited[startRow][startCol] = true;

        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        while (!queue.isEmpty()) {
            int[] curr = queue.poll();
            int row = curr[0];
            int col = curr[1];

            for (int[] dir : directions) {
                int newRow = row + dir[0];
                int newCol = col + dir[1];

                // If water reaches grid boundary, it's not a lake
                if (newRow < 0 || newRow >= rows || newCol < 0 || newCol >= cols) {
                    return false;
                }

                // If we hit land from our island, that's fine (it's the shore)
                if (image[newRow][newCol].equals("green")) {
                    continue;
                }

                // If water connects to area outside the island, it's not a lake
                if (image[newRow][newCol].equals("blue")) {
                    // Check if this water leads outside our island
                    // We need to ensure all surrounding area has some island land
                    if (!hasIslandNeighbor(island, newRow, newCol, rows, cols)) {
                        return false;
                    }

                    if (!visited[newRow][newCol]) {
                        visited[newRow][newCol] = true;
                        queue.offer(new int[]{newRow, newCol});
                    }
                }
            }
        }

        return true;
    }

    /**
     * Checks if a cell has at least one neighboring island land cell
     */
    private boolean hasIslandNeighbor(boolean[][] island, int row, int col,
                                      int rows, int cols) {
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        for (int[] dir : directions) {
            int newRow = row + dir[0];
            int newCol = col + dir[1];

            if (newRow >= 0 && newRow < rows && newCol >= 0 && newCol < cols) {
                if (island[newRow][newCol]) {
                    return true;
                }
            }
        }

        return false;
    }

    public static void main(String[] args) {
        LakeCounter solution = new LakeCounter();

        // Test based on problem description
        String[][] image = createTestImage();

        System.out.println("count_lakes(image, (2,2)) = " +
                solution.countLakes(image, new int[]{2, 2})); // Expected: 0

        System.out.println("count_lakes(image, (6,5)) = " +
                solution.countLakes(image, new int[]{6, 5})); // Expected: 1

        System.out.println("count_lakes(image, (12,3)) = " +
                solution.countLakes(image, new int[]{12, 3})); // Expected: 2
    }

    private static String[][] createTestImage() {
        // Create 20x8 grid (20 columns, 8 rows)
        String[][] image = new String[8][20];

        // Fill with water
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 20; j++) {
                image[i][j] = "blue";
            }
        }

        // Island 1: Horizontal line (2,2) to (4,2) - no lakes
        for (int j = 2; j <= 4; j++) {
            image[2][j] = "green";
        }

        // Island 2: 3x3 square (5,4) to (7,6) with center as water - 1 lake
        for (int i = 4; i <= 6; i++) {
            for (int j = 5; j <= 7; j++) {
                image[i][j] = "green";
            }
        }
        image[5][6] = "blue"; // Center pixel is the lake

        // Island 3: Rectangle with 2 lakes
        // Based on description: (11,3) to (16,4)
        for (int i = 3; i <= 4; i++) {
            for (int j = 11; j <= 15; j++) {
                image[i][j] = "green";
            }
        }
        // Create 2 separate lakes
        image[3][12] = "blue";
        image[3][14] = "blue";

        return image;
    }
}