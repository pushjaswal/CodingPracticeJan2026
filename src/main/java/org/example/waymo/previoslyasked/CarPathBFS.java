package org.example.waymo.previoslyasked;

import java.util.LinkedList;
import java.util.Queue;

public class CarPathBFS {
    public boolean canReachTop(double x1, double x2, double y1, double y2, double[][] circles) {
        int n = circles.length;
        boolean[] visited = new boolean[n];
        Queue<Integer> queue = new LinkedList<>();

        // 1. Add all circles touching the LEFT wall to the queue
        for (int i = 0; i < n; i++) {
            if (circles[i][0] - circles[i][2] <= x1) {
                queue.add(i);
                visited[i] = true;
            }
        }

        // 2. Process the queue
        while (!queue.isEmpty()) {
            int curr = queue.poll();

            // Check if this circle touches the RIGHT wall
            if (circles[curr][0] + circles[curr][2] >= x2) {
                return false; // Path BLOCKED
            }

            // Look for neighbors (intersecting circles)
            for (int next = 0; next < n; next++) {
                if (!visited[next] && intersect(circles[curr], circles[next])) {
                    visited[next] = true;
                    queue.add(next);
                }
            }
        }

        return true; // No complete fence found, car can pass
    }

    private boolean intersect(double[] c1, double[] c2) {
        double distSq = Math.pow(c1[0] - c2[0], 2) + Math.pow(c1[1] - c2[1], 2);
        double radSumSq = Math.pow(c1[2] + c2[2], 2);
        return distSq <= radSumSq;
    }
}
