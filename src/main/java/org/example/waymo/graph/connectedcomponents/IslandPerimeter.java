package org.example.waymo.graph.connectedcomponents;

public class IslandPerimeter {

    public int islandPerimeter(int[][] grid) {

        int perimeter = 0;

        for(int r = 0; r < grid.length; r++) {
            for(int c = 0; c < grid[0].length; c++) {
                if(grid[r][c] == 1) {
                    perimeter += countWaterNeighbors(grid, r, c);
                }
            }
        }
        return  perimeter;
    }

    private int countWaterNeighbors(int[][] grid, int r, int c) {
        int waterCount = 0;

        if (r + 1 >= grid.length || grid[r + 1][c] == 0) {
            waterCount++;
        }
        if (r - 1 < 0 || grid[r - 1][c] == 0) {
            waterCount++;
        }
        if (c + 1 >=  grid[0].length || grid[r][c + 1] == 0) {
            waterCount++;
        }
        if (c - 1 < 0 || grid[r][c - 1] == 0) {
            waterCount++;
        }

        return waterCount;
    }

}
