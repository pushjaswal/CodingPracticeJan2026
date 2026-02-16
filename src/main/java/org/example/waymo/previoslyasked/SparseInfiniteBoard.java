package org.example.waymo.previoslyasked;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

public class SparseInfiniteBoard {

    public int minMoves(int[][] obstacles, int targetX, int targetY) {
        // Store obstacles in HashSet for O(1) lookup
        Set<String> obstacleSet = new HashSet<>();
        for (int[] obs : obstacles) {
            obstacleSet.add(obs[0] + "," + obs[1]);
        }

        // BFS
        Queue<int[]> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();

        // Start at (0, 0)
        queue.offer(new int[]{0, 0, 0});  // [x, y, distance]
        visited.add("0,0");

        int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};

        while (!queue.isEmpty()) {
            int[] curr = queue.poll();
            int x = curr[0];
            int y = curr[1];
            int dist = curr[2];

            // Reached target
            if (x == targetX && y == targetY) {
                return dist;
            }

            // Try 4 directions
            for (int[] dir : dirs) {
                int nx = x + dir[0];
                int ny = y + dir[1];
                String key = nx + "," + ny;

                // Skip if obstacle
                if (obstacleSet.contains(key)) continue;

                // Skip if visited
                if (visited.contains(key)) continue;

                // Add to queue
                visited.add(key);
                queue.offer(new int[]{nx, ny, dist + 1});
            }
        }

        // Cannot reach target
        return -1;
    }

    public static void main(String[] args) {
        SparseInfiniteBoard solution = new SparseInfiniteBoard();

        // Test 6 - Truly blocked
        int[][] obstacles6 = {{1,0}, {0,1}, {0,-1}, {-1,0}};
        System.out.println("Test 6 (blocked): " + solution.minMoves(obstacles6, 2, 0));
        // Expected: -1 (completely surrounded)

        // Test 7 - Wall blocking direct path
        int[][] obstacles7 = {{1,0}, {1,1}, {1,-1}};
        System.out.println("Test 7 (wall): " + solution.minMoves(obstacles7, 3, 0));
        // Expected: 6 (must go around vertical wall)

        // Test 8 - Path with detour
        int[][] obstacles8 = {{1,0}};
        System.out.println("Test 8 (detour): " + solution.minMoves(obstacles8, 2, 0));
        // Expected: 4
        // Path: (0,0) → (0,1) → (1,1) → (2,1) → (2,0)
    }
}
