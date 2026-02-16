package org.example.waymo.graph.multisourcebfs;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.Queue;

/**
 * You are given a m x n grid with:
 * - -1: wall (obstacle)
 * - 0: gate (source)
 * - INF (2147483647): empty room
 *
 * Fill each empty room with the distance to its NEAREST gate.
 *
 * Example:
 * Input:
 * INF  -1   0   INF
 * INF  INF  INF  -1
 * INF  -1   INF  -1
 * 0    -1   INF  INF
 *
 * Output:
 * 3   -1   0   1
 * 2    2   1  -1
 * 1   -1   2  -1
 * 0   -1   3   4
 */

public class WallsAndGates {

    public int[][] wallsAndGates(int[][] rooms) {

        if(rooms == null || rooms.length == 0) return rooms;

        int rows = rooms.length;
        int cols = rooms[0].length;

        Queue<int[]> queue = new LinkedList<>();
        int[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

        for (int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                if(rooms[r][c] == 0) queue.offer(new int[]{r, c});
            }
        }

        while (!queue.isEmpty()) {
            int[] room = queue.poll();
            int r = room[0], c = room[1];

            for(int[] dir: dirs) {
                int nr = r + dir[0], nc = c + dir[1];

                if(nr >= 0 && nc >= 0 && nr < rows && nc < cols && rooms[nr][nc] == Integer.MAX_VALUE) {
                    rooms[nr][nc] = 1 + rooms[r][c];
                    queue.offer(new int[]{nr, nc});
                }
            }
        }

        return rooms;
    }

    public static void main(String[] args) {
        WallsAndGates wallsAndGates = new WallsAndGates();
        int INF = Integer.MAX_VALUE;

        int[][] rooms = {
                {INF, -1, 0, INF},
                {INF, INF, INF, -1},
                {INF, -1, INF, -1},
                {0, -1, INF, INF}
        };

        System.out.println(Arrays.deepToString(wallsAndGates.wallsAndGates(rooms)));
    }
}