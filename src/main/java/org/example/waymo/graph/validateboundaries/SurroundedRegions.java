package org.example.waymo.graph.validateboundaries;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Given a 2D board with 'X' and 'O':
 * - Capture all 'O' regions that are completely surrounded by 'X'
 * - "Capture" means flip them to 'X'
 * - An 'O' region is NOT captured if it touches the boundary
 *
 * Example:
 * Input:
 * X X X X
 * X O O X
 * X X O X
 * X O X X
 *
 * Output:
 * X X X X
 * X X X X
 * X X X X
 * X O X X
 *
 * Explanation:
 * - The O's at (1,1), (1,2), (2,2) are surrounded → flip to X
 * - The O at (3,1) touches the boundary → DON'T flip
 */

public class SurroundedRegions {

    public char[][] solve(char[][] board) {
        if (board == null || board.length == 0) return board;

        int m = board.length;
        int n = board[0].length;

        Set<String> safe = new HashSet<>();

        for(int r = 0; r < m; r++)  {
            if(board[r][0] == 'O')  dfs(board, r, 0, m, n);
            if(board[r][n - 1] == 'O')  dfs(board, r, n - 1, m, n);
        }

        for(int c = 0; c < n; c++)  {
            if(board[0][c] == 'O') dfs(board, 0, c, m, n);
            if(board[m - 1][c] == 'O') dfs(board, m - 1, c, m, n);
        }

        for(int r = 0; r < m; r++) {
            for(int c = 0; c < n; c++) {
                if(board[r][c] == 'O') board[r][c] = 'X';
                else if(board[r][c] == 'S') board[r][c] = 'O';
            }
        }
        return board;
    }

    private void dfs(char[][] board, int r, int c, int m, int n) {

        if(r < 0 || c < 0 || r >= m || c >= n || board[r][c] != 'O') return;

        board[r][c] = 'S';

        dfs(board, r + 1, c, m, n);
        dfs(board, r - 1, c, m, n);
        dfs(board, r, c + 1, m, n);
        dfs(board, r, c - 1, m, n);
    }

    public static void main(String[] args) {
        SurroundedRegions surroundedRegions = new SurroundedRegions();
        char[][] islands = {
                {'X', 'X', 'X', 'X', 'X', 'O', 'O'},
                {'X', 'X', 'X', 'X', 'X', 'O', 'X'},
                {'X', 'X', 'X', 'X', 'X', 'O', 'X'},
                {'X', 'X', 'O', 'X', 'X', 'X', 'X'},
                {'X', 'X', 'O', 'X', 'X', 'X', 'X'},
                {'X', 'X', 'X', 'X', 'X', 'X', 'X'},
                {'X', 'X', 'X', 'X', 'X', 'X', 'X'}
        };

        System.out.println(Arrays.deepToString(surroundedRegions.solve(islands))
                .replace("], ", "],\n "));

    }

}
