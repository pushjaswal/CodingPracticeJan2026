package org.example.waymo.graph.multisourcebfs;

import com.google.gson.stream.JsonToken;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.Queue;

public class NearestXAndY {

    public int[][][] findDistances(char[][] grid) {

        if(grid == null || grid.length == 0) return new int[][][]{};

        int m = grid.length;
        int n = grid[0].length;

        int[][][]  result = new int[m][n][2];

        int[][] distX = bfsFromType(grid, 'X');
        int[][] distY = bfsFromType(grid, 'Y');

        for(int r = 0; r < m; r++) {
            for(int c = 0; c < n; c++) {
                result[r][c][0] = distX[r][c];
                result[r][c][1] = distY[r][c];
            }
        }
        return result;
    }

    private int[][] bfsFromType(char[][] grid, char symbol) {

        int m = grid.length;
        int n = grid[0].length;

        int[][] result = new int[m][n];
        for(int[] row: result) {
            Arrays.fill(row, Integer.MAX_VALUE);
        }

        Queue<int[]> queue = new LinkedList<>();

        for(int r = 0; r < m; r++) {
            for(int c = 0; c < n; c++) {
                if(grid[r][c] == symbol) {
                    queue.offer(new int[]{r, c});
                    result[r][c] = 0;
                }
            }
        }

        int[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            int r = cell[0], c = cell[1];

            for(int[] dir: dirs) {
                int nr = r + dir[0], nc = c + dir[1];

                if(nr >= 0 && nc >= 0 && nr < m && nc < n) {
                    if(result[r][c] + 1 < result[nr][nc]) {
                        result[nr][nc] = result[r][c] + 1;
                        queue.offer(new int[]{nr, nc});

                    }
                }
            }
        }
        return result;
    }

    public static void main(String[] args) {
        NearestXAndY solution = new NearestXAndY();

        // Test 1
        char[][] grid1 = {
                {'X', '.', '.'},
                {'.', '.', '.'},
                {'.', '.', 'Y'}
        };

        int[][][] result1 = solution.findDistances(grid1);
        System.out.println("Test 1:");
//        printResult(result1);
        System.out.println(Arrays.deepToString(result1));
    }
}
