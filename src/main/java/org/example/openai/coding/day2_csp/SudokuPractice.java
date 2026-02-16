package org.example.openai.coding.day2_csp;

/**
 * Day 2: Constraint Satisfaction Problems (CSP) Task: Implement a Sudoku Solver
 * with MRV Optimization.
 *
 * Input: 9x9 Grid. '.' represents empty. Goal: Fill it.
 */
public class SudokuPractice {

    public void solveSudoku(char[][] board) {
        solve(board);
    }

    private boolean solve(char[][] board) {
        // TODO Step 1: Find the "Best" empty cell to fill.
        // Naive: Just find the first '.'
        // Advanced (MRV): Find '.' with fewest valid options.

        int[] bestCell = findEmptyCell(board); // Returns {row, col} or null if done

        if (bestCell == null) {
            return true; // Solved!
        }
        int row = bestCell[0];
        int col = bestCell[1];

        // Try numbers 1-9
        for (char c = '1'; c <= '9'; c++) {
            if (isValid(board, row, col, c)) {
                board[row][col] = c;

                if (solve(board)) {
                    return true;
                }

                board[row][col] = '.'; // Backtrack
            }
        }
        return false;
    }

    // TODO: Implement this to find the next cell.
    // Start simple: Find FIRST empty cell.
    // optimization: Find empty cell with MINIMUM legal moves.
    private int[] findEmptyCell(char[][] board) {
        int[] bestCell = new int[2];
        int min = Integer.MAX_VALUE;
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 9; j++) {
                if (board[i][j] == '.') {
                    int currMin = 0;
                    for(char num = '1'; num <= '9'; num++) {
                        if(isValid(board, i, j, num)) currMin++;
                    }
                    if (currMin < min)  {
                        bestCell = new int[] {i, j};
                        min = currMin;
                    }
                }
            }
        }
        if (min == Integer.MAX_VALUE) return null;
        return bestCell;
    }

    // Check row, col, and 3x3 subgrid
    private boolean isValid(char[][] board, int row, int col, char c) {
        if(row >= board.length || col >= board.length || row < 0 || col < 0) return false;
        for(int i = 0; i < board.length; i++) {
            if(board[i][col] == c || board[row][i] == c) return false;
        }
        int startRow = (row/3) * 3;
        int startCol = (col/3) * 3;
        for(int i = startRow; i < startRow + 3; i++) {
            for(int j = startCol; j < startCol + 3; j++) {
                if(board[i][j] == c) return false;
            }
        }

        return true;
    }

    public static void main(String[] args) {
        char[][] board = {
            {'5', '3', '.', '.', '7', '.', '.', '.', '.'},
            {'6', '.', '.', '1', '9', '5', '.', '.', '.'},
            {'.', '9', '8', '.', '.', '.', '.', '6', '.'},
            {'8', '.', '.', '.', '6', '.', '.', '.', '3'},
            {'4', '.', '.', '8', '.', '3', '.', '.', '1'},
            {'7', '.', '.', '.', '2', '.', '.', '.', '6'},
            {'.', '6', '.', '.', '.', '.', '2', '8', '.'},
            {'.', '.', '.', '4', '1', '9', '.', '.', '5'},
            {'.', '.', '.', '.', '8', '.', '.', '7', '9'}
        };

        new SudokuPractice().solveSudoku(board);
        printBoard(board);
    }

    private static void printBoard(char[][] board) {
        for (char[] row : board) {
            for (char c : row) {
                System.out.print(c + " ");
            }
            System.out.println();
        }
    }
}
