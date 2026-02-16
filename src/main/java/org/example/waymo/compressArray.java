package org.example.waymo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class compressArray {

    public int[][] compressArray(int[][] matrix) {
        int rows = matrix.length;
        int cols = matrix[0].length;
        int[][] res = new int[rows][cols];

        // value, r, c
        List<int[]> sortedEntries = new ArrayList<>();
        for(int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                sortedEntries.add(new int[]{matrix[r][c], r, c});
            }
        }

        sortedEntries.sort(Comparator.comparingInt(a -> a[0]));

        int[] rowMax = new int[rows];
        int[] colMax = new int[cols];

        for(int[] entry: sortedEntries) {
            int r = entry[1];
            int c = entry[2];

            int rank = Math.max(rowMax[r], colMax[c]) + 1;

            res[r][c] = rank;
            rowMax[r] = rank;
            colMax[c] = rank;
        }

        return res;
    }
}
