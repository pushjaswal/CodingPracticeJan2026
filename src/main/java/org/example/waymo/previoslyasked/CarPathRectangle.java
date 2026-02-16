package org.example.waymo.previoslyasked;

import java.util.*;

public class CarPathRectangle {
    class DSU {
        int[] parent;
        DSU(int n) {
            parent = new int[n];
            for (int i = 0; i < n; i++) parent[i] = i;
        }
        int find(int i) {
            if (parent[i] == i) return i;
            return parent[i] = find(parent[i]);
        }
        void union(int i, int j) {
            int rootI = find(i);
            int rootJ = find(j);
            if (rootI != rootJ) parent[rootI] = rootJ;
        }
    }

    public boolean canReachTop(double x1, double x2, double y1, double y2, double[][] circles) {
        int n = circles.length;
        DSU dsu = new DSU(n + 2);
        int LEFT = n;   // Virtual node for left wall
        int RIGHT = n + 1; // Virtual node for right wall

        for (int i = 0; i < n; i++) {
            double cx = circles[i][0];
            double cy = circles[i][1];
            double cr = circles[i][2];

            // 1. Check intersection with Left Wall
            if (cx - cr <= x1) dsu.union(i, LEFT);

            // 2. Check intersection with Right Wall
            if (cx + cr >= x2) dsu.union(i, RIGHT);

            // 3. Check intersection with other circles
            for (int j = i + 1; j < n; j++) {
                double distSq = Math.pow(cx - circles[j][0], 2) + Math.pow(cy - circles[j][1], 2);
                double radSumSq = Math.pow(cr + circles[j][2], 2);
                if (distSq <= radSumSq) {
                    dsu.union(i, j);
                }
            }
        }

        // If LEFT and RIGHT are connected, the path is blocked.
        return dsu.find(LEFT) != dsu.find(RIGHT);
    }
}