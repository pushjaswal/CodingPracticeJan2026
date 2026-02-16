package org.example.waymo.previoslyasked;

import java.util.*;

public class SparseArrayCompression {

    private Map<Integer, Integer> rowMap;
    private Map<Integer, Integer> colMap;
    private int[][] compressedGrid;
    private List<Integer> originalRows;    // compressed row → original row
    private List<Integer> originalCols;

    public SparseArrayCompression(int[][] sparse) {
        compress(sparse);
    }


    public void compress(int[][] sparse) {

        if(sparse == null || sparse.length == 0) {
            compressedGrid =  new int[0][0];
            return;
        }

        int m = sparse.length;
        int n = sparse[0].length;

        Set<Integer> rows = new TreeSet<>();
        Set<Integer> cols = new TreeSet<>();

        for(int r = 0; r < m; r++) {
            for(int c = 0; c < n; c++) {
                if(sparse[r][c] != 0) {
                    rows.add(r);
                    cols.add(c);
                }
            }
        }

        if (rows.isEmpty() || cols.isEmpty()) {
            compressedGrid = new int[0][0];
            return;
        }

        originalRows = new ArrayList<>(rows);
        originalCols = new ArrayList<>(cols);

        rowMap = new HashMap<>();
        colMap = new HashMap<>();


        for (int i = 0; i < originalRows.size(); i++) {
            rowMap.put(originalRows.get(i), i);
        }

        for (int i = 0; i < originalCols.size(); i++) {
            colMap.put(originalCols.get(i), i);
        }

        compressedGrid = new int[rows.size()][cols.size()];
        for(int r = 0; r < originalCols.size(); r++) {
            for(int c = 0; c < cols.size(); c++) {
                int origRow = originalRows.get(r);
                int origCol = originalCols.get(c);
                compressedGrid[r][c] = sparse[origRow][origCol];
            }
        }
    }

    public int get(int row, int col) {
        if(!rowMap.containsKey(row) || !colMap.containsKey(col)) {
            return 0;
        }
        return compressedGrid[rowMap.get(row)][colMap.get(col)];
    }

    public int[][] getCompressed() {
        return compressedGrid;
    }

    public void printCompression() {
        System.out.println("Original rows: " + originalRows);
        System.out.println("Original cols: " + originalCols);
        System.out.println("Compressed array:");
        for (int[] row : compressedGrid) {
            System.out.println(Arrays.toString(row));
        }
    }

    public static void main(String[] args) {
        // Test 1: Example from problem
        System.out.println("=== Test 1 ===");
        int[][] sparse1 = {
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 5, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 7, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 9, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0, 0, 0}
        };

        SparseArrayCompression comp1 = new SparseArrayCompression(sparse1);

        comp1.printCompression();
        System.out.println("get(1,2) = " + comp1.get(1, 2));  // 5
        System.out.println("get(3,7) = " + comp1.get(3, 7));  // 7
        System.out.println("get(6,1) = " + comp1.get(6, 1));  // 9
        System.out.println("get(0,0) = " + comp1.get(0, 0));  // 0

        // Test 2: Corner values
        System.out.println("\n=== Test 2 ===");
        int[][] sparse2 = new int[1000][1000];
        sparse2[0][0] = 1;
        sparse2[0][999] = 2;
        sparse2[999][0] = 3;
        sparse2[999][999] = 4;

        SparseArrayCompression comp2 = new SparseArrayCompression(sparse2);
        comp2.printCompression();
        System.out.println("Original: 1,000,000 cells");
        System.out.println("Compressed: " + (comp2.getCompressed().length * comp2.getCompressed()[0].length) + " cells");
        System.out.println("get(0,0) = " + comp2.get(0, 0));      // 1
        System.out.println("get(999,999) = " + comp2.get(999, 999));  // 4

        // Test 3: 5×5 example
        System.out.println("\n=== Test 3 ===");
        int[][] sparse3 = {
                {1, 0, 0, 0, 2},
                {0, 0, 0, 0, 0},
                {0, 0, 3, 0, 0},
                {0, 0, 0, 0, 0},
                {4, 0, 0, 0, 5}
        };

        SparseArrayCompression comp3 = new SparseArrayCompression(sparse3);
        comp3.printCompression();
        System.out.println("get(0,0) = " + comp3.get(0, 0));  // 1
        System.out.println("get(2,2) = " + comp3.get(2, 2));  // 3
        System.out.println("get(4,4) = " + comp3.get(4, 4));  // 5
        System.out.println("get(1,1) = " + comp3.get(1, 1));  // 0
    }
}
