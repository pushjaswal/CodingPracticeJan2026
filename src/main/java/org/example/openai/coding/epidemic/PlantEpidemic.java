package org.example.openai.coding.epidemic;

import java.util.LinkedList;
import java.util.Queue;

public class PlantEpidemic {

    private char[][] grid;
    private int[][] infectedDays;  // Track how long each cell has been infected
    private int rows, cols;
    private int threshold;  // T: min infected neighbors to spread
    private int immuneDays; // D: days until infected becomes immune (0 = never)

    // 8 directions (including diagonals)
    private static final int[][] DIRS = {
        {-1,-1}, {-1,0}, {-1,1},
        {0,-1},          {0,1},
        {1,-1},  {1,0},  {1,1}
    };


    public PlantEpidemic(char[][] grid, int threshold, int immuneDays) {
        this.rows = grid.length;
        this.cols = grid[0].length;
        this.threshold = threshold;
        this.immuneDays = immuneDays;

        // Deep copy the grid
        this.grid = new char[rows][cols];
        this.infectedDays = new int[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                this.grid[r][c] = grid[r][c];
                if (grid[r][c] == 'X') {
                    this.infectedDays[r][c] = 1;  // Already infected for 1 day
                }
            }
        }
    }

    public int simulateUntilStable() {
        int days = 0;

        while (true) {
            char[][] next = new char[rows][cols];
            int[][] nextDays = new int[rows][cols];
            boolean changed = false;

            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    char current = grid[r][c];

                    if (current == 'I') {
                        // Part 2: Immune stays immune
                        next[r][c] = 'I';

                    } else if (current == 'X') {
                        // Currently infected
                        nextDays[r][c] = infectedDays[r][c] + 1;

                        // Part 3: Check if becomes immune after D days
                        if (immuneDays > 0 && nextDays[r][c] > immuneDays) {
                            next[r][c] = 'I';
                            changed = true;
                        } else {
                            next[r][c] = 'X';
                        }

                    } else {
                        // Healthy plant - check if gets infected
                        int infectedNeighbors = countInfectedNeighbors(r, c);

                        if (infectedNeighbors >= threshold) {
                            next[r][c] = 'X';
                            nextDays[r][c] = 1;
                            changed = true;
                        } else {
                            next[r][c] = '.';
                        }
                    }
                }
            }

            if (!changed) break;

            grid = next;
            infectedDays = nextDays;
            days++;
        }

        return days;
    }

    private int countInfectedNeighbors(int r, int c) {
        int count = 0;
        for (int[] d : DIRS) {
            int nr = r + d[0];
            int nc = c + d[1];
            if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && grid[nr][nc] == 'X') {
                count++;
            }
        }
        return count;
    }

    public void printGrid() {
        for (char[] row : grid) {
            System.out.println(new String(row));
        }
        System.out.println();
    }

    public char[][] getGrid() {
        return grid;
    }

    public static void main(String[] args) {
        // Test Part 1: Basic spread with T=1
        System.out.println("=== Part 1: Basic Spread (T=1) ===");
        char[][] grid1 = {
            {'X', '.', '.'},
            {'.', '.', '.'},
            {'.', '.', '.'}
        };
        PlantEpidemic sim1 = new PlantEpidemic(grid1, 1, 0);
        System.out.println("Initial:");
        sim1.printGrid();
        int days1 = sim1.simulateUntilStable();
        System.out.println("After " + days1 + " days:");
        sim1.printGrid();

        // Test Part 2: With immune plants
        System.out.println("=== Part 2: With Immune Plants (T=1) ===");
        char[][] grid2 = {
            {'X', '.', '.'},
            {'.', 'I', '.'},  // Immune plant blocks spread
            {'.', '.', '.'}
        };
        PlantEpidemic sim2 = new PlantEpidemic(grid2, 1, 0);
        System.out.println("Initial:");
        sim2.printGrid();
        int days2 = sim2.simulateUntilStable();
        System.out.println("After " + days2 + " days:");
        sim2.printGrid();

        // Test Part 3: Infected becomes immune after D=2 days
        System.out.println("=== Part 3: Infected→Immune after D=2 days (T=1) ===");
        char[][] grid3 = {
            {'X', '.', '.', '.', '.'},
            {'.', '.', '.', '.', '.'},
            {'.', '.', '.', '.', '.'}
        };
        PlantEpidemic sim3 = new PlantEpidemic(grid3, 1, 2);
        System.out.println("Initial:");
        sim3.printGrid();
        int days3 = sim3.simulateUntilStable();
        System.out.println("After " + days3 + " days:");
        sim3.printGrid();

        // Test with higher threshold T=2
        System.out.println("=== Part 1 with T=2 (needs 2 infected neighbors) ===");
        char[][] grid4 = {
            {'X', 'X', '.'},
            {'.', '.', '.'},
            {'.', '.', '.'}
        };
        PlantEpidemic sim4 = new PlantEpidemic(grid4, 2, 0);
        System.out.println("Initial:");
        sim4.printGrid();
        int days4 = sim4.simulateUntilStable();
        System.out.println("After " + days4 + " days:");
        sim4.printGrid();
    }
}
