package org.example.waymo.graph.combinesgraphpatters;

import java.util.LinkedList;
import java.util.Queue;

public class ShortestBridge {

    public int shortestBridge(int[][] grid) {
        if(grid == null || grid.length == 0) return 0;

        int rows = grid.length, cols = grid[0].length;

        Queue<int[]> queue = new LinkedList<>();

        // Find the island cells
        boolean found = false;
        for(int r = 0; r < rows && !found; r++) {
            for(int c = 0; c < cols && !found; c++) {
                if(grid[r][c] == 1)  {
                    dfs(grid, r, c, rows, cols, queue);
                    found = true;
                }
            }
        }

        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int distance = 0;
        while (!queue.isEmpty()) {
            int size = queue.size();

            for(int i = 0; i < size; i++) {
                int[] cell = queue.poll();
                int r = cell[0], c = cell[1];

                for(int[] dir: dirs) {
                    int nr = r + dir[0], nc = c + dir[1];

                    if (nr < 0 || nc < 0 || nr >= rows || nc >= cols || grid[nr][nc] == 2) continue;

                    if(grid[nr][nc] == 1) return distance;

                    grid[nr][nc] = 2;
                    queue.offer(new int[]{nr, nc});

                }
            }
            distance++;
        }
        return -1;
    }

    private void dfs(int[][] grid, int r, int c, int rows, int cols,
                     Queue<int[]> queue) {

        if(r < 0 || c < 0 || r >= rows || c >= cols || grid[r][c] != 1) return;

        grid[r][c] = 2;
        queue.offer(new int[] {r, c});

        dfs(grid, r + 1, c, rows, cols, queue);
        dfs(grid, r - 1, c, rows, cols, queue);
        dfs(grid, r, c + 1, rows, cols, queue);
        dfs(grid, r, c - 1, rows, cols, queue);
    }

    public static void main(String[] args) {
        ShortestBridge shortestBridge = new ShortestBridge();

        int[][] grid1 = {
                {0,1,0},
                {0,0,0},
                {0,0,1}
        };
        System.out.println(shortestBridge.shortestBridge(grid1));
        // Expected: 2

        int[][] grid2 = {
                {1,1,1,1,1},
                {1,0,0,0,1},
                {1,0,1,0,1},
                {1,0,0,0,1},
                {1,1,1,1,1}
        };
        System.out.println(shortestBridge.shortestBridge(grid2));
        // Expected: 1


    }
}
