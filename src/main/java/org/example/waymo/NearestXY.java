package org.example.waymo;

import java.util.*;

public class NearestXY {
    public int findNearest(char[][] grid) {
        int rows = grid.length;
        int cols = grid[0].length;
        Queue<int[]> queue = new LinkedList<>();
        boolean[][] visited = new boolean[rows][cols];

        // 1. Initialize: Find all 'X's and treat them as starting points
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] == 'X') {
                    queue.offer(new int[]{r, c, 0}); // {row, col, distance}
                    visited[r][c] = true;
                }
            }
        }

        int[][] dirs = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

        // 2. BFS Expansion
        while (!queue.isEmpty()) {
            int[] curr = queue.poll();
            int r = curr[0], c = curr[1], dist = curr[2];

            for (int[] d : dirs) {
                int nr = r + d[0];
                int nc = c + d[1];

                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && !visited[nr][nc]) {
                    if (grid[nr][nc] == 'Y') {
                        return dist + 1; // Found the nearest 'Y'!
                    }

                    if (grid[nr][nc] != 'O') { // 'O' is the obstacle
                        visited[nr][nc] = true;
                        queue.offer(new int[]{nr, nc, dist + 1});
                    }
                }
            }
        }

        return -1; // No 'Y' reachable from any 'X'
    }
}