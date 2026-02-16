package org.example.waymo.graph.combinesgraphpatters;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.Queue;

public class UpdateMatrix {

    public int[][] updateMatrix(int[][] mat) {

        if(mat == null || mat.length == 0) return mat;

        int rows = mat.length, cols = mat[0].length;

        Queue<int[]> queue = new LinkedList<>();

        // find all the zeros
        for(int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                if(mat[r][c] == 0) queue.offer(new int[]{r, c});
                else mat[r][c] = -1;
            }
        }

        int[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            int r = cell[0], c = cell[1];

            for(int[] dir: dirs) {
                int nr = r + dir[0], nc = c + dir[1];

                if(nr >= 0 && nc >= 0 && nr < rows && nc < cols && mat[nr][nc] == -1) {
                    mat[nr][nc] = 1 + mat[r][c];
                    queue.offer(new int []{nr, nc});
                }
            }
        }
        return mat;
    }

    public static void main(String[] args) {
        UpdateMatrix updateMatrix = new UpdateMatrix();

        int[][] mat = {
                {0, 0, 0},
                {0, 1, 0},
                {1, 1, 1},
        };

        System.out.println(Arrays.deepToString(updateMatrix.updateMatrix(mat)));
    }
}
