package org.example.waymo.previoslyasked;


import java.util.*;

/**
 * Q3 / LC 886: Possible Bipartition (Waymo Question!)
 *
 * Graph coloring with BFS
 * Check if graph is bipartite (can 2-color)
 */
public class PossibleBipartition {

    public boolean possibleBipartition(int n, int[][] dislikes) {
        // Build adjacency list
        List<List<Integer>> graph = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            graph.add(new ArrayList<>());
        }

        for (int[] dislike : dislikes) {
            int a = dislike[0];
            int b = dislike[1];
            graph.get(a).add(b);
            graph.get(b).add(a);
        }

        // Color array: 0 = uncolored, 1 = red, 2 = blue
        int[] colors = new int[n + 1];

        // Try to color each component (graph might be disconnected)
        for (int i = 1; i <= n; i++) {
            if (colors[i] == 0) {
                // Not colored yet, start BFS
                if (!bfsColor(i, graph, colors)) {
                    return false;  // Found conflict
                }
            }
        }

        return true;  // Successfully colored all nodes
    }

    private boolean bfsColor(int start, List<List<Integer>> graph, int[] colors) {
        Queue<Integer> queue = new LinkedList<>();
        queue.offer(start);
        colors[start] = 1;  // Color start node as red

        while (!queue.isEmpty()) {
            int curr = queue.poll();
            int currColor = colors[curr];
            int neighborColor = (currColor == 1) ? 2 : 1;  // Opposite color

            for (int neighbor : graph.get(curr)) {
                if (colors[neighbor] == 0) {
                    // Not colored yet, color it opposite
                    colors[neighbor] = neighborColor;
                    queue.offer(neighbor);
                } else if (colors[neighbor] != neighborColor) {
                    // Already colored, but wrong color!
                    return false;  // Conflict!
                }
                // else: already colored correctly, continue
            }
        }

        return true;  // Successfully colored this component
    }

    public static void main(String[] args) {
        PossibleBipartition solution = new PossibleBipartition();

        // Test 1
        int[][] dislikes1 = {{1,2}, {1,3}, {2,4}};
        System.out.println("Test 1: " + solution.possibleBipartition(4, dislikes1));
        // Expected: true

        // Test 2 - Triangle (odd cycle)
        int[][] dislikes2 = {{1,2}, {1,3}, {2,3}};
        System.out.println("Test 2: " + solution.possibleBipartition(3, dislikes2));
        // Expected: false

        // Test 3 - Odd cycle of 5
        int[][] dislikes3 = {{1,2}, {2,3}, {3,4}, {4,5}, {1,5}};
        System.out.println("Test 3: " + solution.possibleBipartition(5, dislikes3));
        // Expected: false

        // Test 4 - Disconnected components
        int[][] dislikes4 = {{1,2}, {3,4}};
        System.out.println("Test 4: " + solution.possibleBipartition(5, dislikes4));
        // Expected: true

        // Test 5 - No dislikes
        int[][] dislikes5 = {};
        System.out.println("Test 5: " + solution.possibleBipartition(4, dislikes5));
        // Expected: true

        // Test 6 - Even cycle (can be 2-colored)
        int[][] dislikes6 = {{1,2}, {2,3}, {3,4}, {4,1}};
        System.out.println("Test 6: " + solution.possibleBipartition(4, dislikes6));
        // Expected: true
    }
}
