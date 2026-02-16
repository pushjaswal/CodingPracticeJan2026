package org.example.waymo.graph.multisourcebfs;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Grid contains:
 * - 0: empty cell
 * - 1: fresh orange
 * - 2: rotten orange
 *
 * Every minute, rotten oranges spread to adjacent (4-directional) fresh oranges.
 *
 * Return: Minimum minutes until NO fresh oranges remain.
 * If impossible, return -1.
 *
 * Example:
 * Input:
 * 2 1 1
 * 1 1 0
 * 0 1 1
 *
 * Minute 0:
 * 2 1 1
 * 1 1 0
 * 0 1 1
 *
 * Minute 1:
 * 2 2 1
 * 2 1 0
 * 0 1 1
 *
 * Minute 2:
 * 2 2 2
 * 2 2 0
 * 0 1 1
 *
 * Minute 3:
 * 2 2 2
 * 2 2 0
 * 0 2 1
 *
 * Minute 4:
 * 2 2 2
 * 2 2 0
 * 0 2 2
 *
 * Output: 4
 */

public class RottenOranges {

    public int orangesRotting(int[][] grid) {
        if(grid == null || grid.length == 0) return 0;

        int rows = grid.length;
        int cols = grid[0].length;

        Queue<int[]> queue = new LinkedList<>();
        int freshCount = 0;
        // find all the rotten oranges
        for(int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                if(grid[r][c] == 2) queue.offer(new int[]{r, c});
                else if(grid[r][c] == 1) freshCount++;
            }
        }

        if(freshCount == 0) return 0;
        // bfs from each rotten orange and mark the fresh ones to rotten until you
        // mark all connected fresh ones.

        int[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

        int minutes = 0;
        while (!queue.isEmpty()) {
            int size = queue.size();

            for(int i = 0; i < size; i++) {
                int[] cell = queue.poll();
                int r = cell[0], c = cell[1];
                for(int[] dir: dirs) {
                    int nr = r + dir[0], nc = c + dir[1];
                    if(nr >= 0 && nc >= 0 && nr < rows && nc < cols && grid[nr][nc] == 1) {
                        grid[nr][nc] = 2;
                        freshCount--;
                        queue.offer(new int[]{nr, nc});
                    }
                }
            }
            if (!queue.isEmpty()) minutes++;
        }
        return freshCount == 0 ? minutes : -1;
    }

    public static void main(String[] args) {
        RottenOranges rottenOranges = new RottenOranges();

        // Test 1: Normal case
        int[][] grid1 = {{2,1,1},{1,1,0},{0,1,1}};
        System.out.println(rottenOranges.orangesRotting(grid1));
        // Expected: 4

        // Test 2: Impossible case
        int[][] grid2 = {{2,1,1},{0,1,1},{1,0,1}};
        System.out.println(rottenOranges.orangesRotting(grid2));
        // Expected: -1 (bottom-right can't be reached)

        // Test 3: No fresh oranges
        int[][] grid3 = {{2,2},{2,2}};
        System.out.println(rottenOranges.orangesRotting(grid3));
        // Expected: 0
    }
}
