package org.example.waymo.previoslyasked;

import java.util.*;

public class GymEquipmentPlacement {

    public int[] findBestLocation(char[][] grid) {

        if(grid == null || grid.length == 0) return new int[]{};

        int m = grid.length;
        int n = grid[0].length;

        List<int[]> equipment = new ArrayList<>();
        for(int r = 0; r < m; r++) {
            for(int c = 0; c < n; c++) {
                if(grid[r][c] == 'E') equipment.add(new int[]{r, c});
            }
        }

        if(equipment.isEmpty()) {
            for(int r = 0; r < m; r++) {
                for (int c = 0; c < n; c++) {
                    if (grid[r][c] == '.') return new int[]{r, c};
                }
            }
        }

        int k = equipment.size();

        int[][][] distances = new int[m][n][k];
        for(int r = 0; r < m; r++) {
            for(int c = 0; c < n; c++) {
                Arrays.fill(distances[r][c], Integer.MAX_VALUE);
            }
        }

        Queue<int[]> queue = new LinkedList<>();
        for(int i = 0; i < k; i++) {
            int r = equipment.get(i)[0];
            int c = equipment.get(i)[1];
            queue.offer(new int[]{r, c, i});
            distances[r][c][i] = 0;
        }


        int[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        while(!queue.isEmpty()) {
            int[] curr = queue.poll();
            int r = curr[0], c = curr[1], idx = curr[2];

            for(int[] dir: dirs) {
                int nr = r + dir[0], nc = c + dir[1];

                if(nr < 0 || nc < 0 || nr >= m || nc >= n || grid[nr][nc] == '#') continue;

                if(distances[r][c][idx] + 1 < distances[nr][nc][idx]) {
                    distances[nr][nc][idx] = distances[r][c][idx] + 1;
                    queue.offer(new int[]{nr, nc, idx});
                }
            }
        }

        int bestRow = -1, bestCol = -1;
        int minMaxDist = Integer.MAX_VALUE;

        for(int r = 0; r < m; r++) {
            for(int c = 0; c < n; c++) {
                if(grid[r][c] !=  '.') continue;

                int maxDist = 0;
                boolean reachable = true;

                for(int idx = 0; idx < k; idx++) {
                    if(distances[r][c][idx] == Integer.MAX_VALUE) {
                        reachable = false;
                        break;
                    }
                    maxDist = Math.max(maxDist, distances[r][c][idx]);
                }

                if(reachable && maxDist < minMaxDist) {
                    minMaxDist = maxDist;
                    bestRow = r;
                    bestCol = c;
                }
            }
        }

        return new int[]{bestRow, bestCol};
    }

    public static void main(String[] args) {
        GymEquipmentPlacement solution = new GymEquipmentPlacement();

        // Test 1
        char[][] grid1 = {
                {'.', '.', '.', '#'},
                {'.', 'E', '.', '#'},
                {'.', '.', '.', '#'},
                {'#', '#', '#', '#'}
        };
        int[] result1 = solution.findBestLocation(grid1);
        System.out.println("Test 1: [" + result1[0] + ", " + result1[1] + "]");

        // Test 2
        char[][] grid2 = {
                {'E', '.', '.', '.'},
                {'.', '#', '#', '.'},
                {'.', '#', '#', '.'},
                {'.', '.', '.', 'E'}
        };
        int[] result2 = solution.findBestLocation(grid2);
        System.out.println("Test 2: [" + result2[0] + ", " + result2[1] + "]");

        // Test 3
        char[][] grid3 = {
                {'.', '.', '.'},
                {'.', 'E', '.'},
                {'.', '.', '.'}
        };
        int[] result3 = solution.findBestLocation(grid3);
        System.out.println("Test 3: [" + result3[0] + ", " + result3[1] + "]");
    }
}
