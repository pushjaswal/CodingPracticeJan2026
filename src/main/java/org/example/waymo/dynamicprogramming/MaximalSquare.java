package org.example.waymo.dynamicprogramming;

public class MaximalSquare {

    public int maximalSquare(char[][] matrix) {
        if(matrix == null || matrix.length == 0) return 0;
        int rows = matrix.length;
        int cols = matrix[0].length;
        int[][] dp = new int[rows][cols];
        int maxSide = 0;
        for(int c = 0; c < cols; c++) {
            dp[0][c] = matrix[0][c] - '0';
            maxSide = Math.max(maxSide, dp[0][c]);
        }
        for(int r = 0; r < rows; r++) {
            dp[r][0] = matrix[r][0] - '0';
            maxSide = Math.max(maxSide, dp[r][0]);
        }
        for(int r = 1; r < rows; r++) {
            for(int c = 1; c < cols; c++) {
                if(matrix[r][c] == '1') {
                    dp[r][c] = 1 + Math.min(Math.min(dp[r - 1][c], dp[r][c - 1]), dp[r - 1][c - 1]);
                    maxSide = Math.max(maxSide, dp[r][c]);
                }
            }
        }
        return maxSide * maxSide;
    }

    public static void main(String[] args) {
        MaximalSquare solution = new MaximalSquare();

        // Test 1
        char[][] matrix1 = {
                {'1','0','1','0','0'},
                {'1','0','1','1','1'},
                {'1','1','1','1','1'},
                {'1','0','0','1','0'}
        };
        System.out.println("Test 1: " + solution.maximalSquare(matrix1));
        // Expected: 4

        // Test 2
        char[][] matrix2 = {
                {'0','1'},
                {'1','0'}
        };
        System.out.println("Test 2: " + solution.maximalSquare(matrix2));
        // Expected: 1

        // Test 3
        char[][] matrix3 = {{'0'}};
        System.out.println("Test 3: " + solution.maximalSquare(matrix3));
        // Expected: 0

        // Test 4
        char[][] matrix4 = {
                {'1','1','1'},
                {'1','1','1'},
                {'1','1','1'}
        };
        System.out.println("Test 4: " + solution.maximalSquare(matrix4));
        // Expected: 9

        // Test 5
        char[][] matrix5 = {
                {'1','1'},
                {'1','1'}
        };
        System.out.println("Test 5: " + solution.maximalSquare(matrix5));
        // Expected: 4
    }

}
