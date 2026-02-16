package org.example.waymo;

import java.util.*;

public class MatrixRankTransformation {
    public int[][] matrixRankTransform(int[][] matrix) {
        int m = matrix.length;
        int n = matrix[0].length;

        // 1. Group coordinates by their values in a sorted order
        // TreeMap provides O(log U) insertion and sorted iteration
        TreeMap<Integer, List<int[]>> map = new TreeMap<>();
        for (int r = 0; r < m; r++) {
            for (int c = 0; c < n; c++) {
                map.computeIfAbsent(matrix[r][c], k -> new ArrayList<>()).add(new int[]{r, c});
            }
        }

        // Trackers for the current maximum rank in each row and column
        int[] rowMax = new int[m];
        int[] colMax = new int[n];
        int[][] res = new int[m][n];

        // 2. Process each unique value from smallest to largest
        for (int val : map.keySet()) {
            List<int[]> positions = map.get(val);

            // Union-Find nodes: 0 to m-1 (rows), m to m+n-1 (columns)
            UnionFind uf = new UnionFind(m + n);

            // Link rows and columns that share this value
            for (int[] pos : positions) {
                uf.union(pos[0], pos[1] + m);
            }

            // 3. Group the positions of the current value into connected components
            // Cells in the same component MUST share the same final rank
            Map<Integer, List<int[]>> components = new HashMap<>();
            for (int[] pos : positions) {
                int root = uf.find(pos[0]); // Root of the connected group
                components.computeIfAbsent(root, k -> new ArrayList<>()).add(pos);
            }

            // 4. For each component, find the minimum possible rank (max(rowMax, colMax) + 1)
            for (List<int[]> component : components.values()) {
                int rank = 0;
                for (int[] pos : component) {
                    // The rank must be greater than the max rank seen so far in this row/col
                    rank = Math.max(rank, Math.max(rowMax[pos[0]], colMax[pos[1]]));
                }

                int finalRank = rank + 1;
                for (int[] pos : component) {
                    res[pos[0]][pos[1]] = finalRank;
                    // Update trackers so future (larger) values know the new "floor"
                    rowMax[pos[0]] = finalRank;
                    colMax[pos[1]] = finalRank;
                }
            }
        }
        return res;
    }
}

/**
 * Optimized Union-Find with Path Compression
 */
class UnionFind {
    private int[] parent;

    public UnionFind(int n) {
        parent = new int[n];
        for (int i = 0; i < n; i++) parent[i] = i;
    }

    public int find(int i) {
        if (parent[i] == i) return i;
        // Path compression: flattens the structure for near O(1) future lookups
        return parent[i] = find(parent[i]);
    }

    public void union(int i, int j) {
        int rootI = find(i);
        int rootJ = find(j);
        if (rootI != rootJ) {
            parent[rootI] = rootJ;
        }
    }
}

