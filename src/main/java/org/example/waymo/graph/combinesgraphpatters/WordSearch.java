package org.example.waymo.graph.combinesgraphpatters;

public class WordSearch {

    // time -> O(2^m.n) | space -> O(m.n)
    public boolean exist(char[][] board, String word) {

        if(board == null || word == null || board.length == 0 || word.isBlank())
            return false;

        int rows = board.length;
        int cols = board[0].length;

        for(int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                if (backtrackDfs(board, r, c, rows, cols,0, word)) return true;
            }
        }

        return false;
    }

    private boolean backtrackDfs(char[][] board, int r, int c, int rows,
                                 int cols, int index, String word) {

        if(index == word.length()) return true;
        if(r < 0 || c < 0 || r >= rows || c >= cols || index >= word.length()) return false;
        if(board[r][c] != word.charAt(index)) return false;

        char prev = board[r][c];
        board[r][c] = '#';

        boolean down = backtrackDfs(board, r + 1, c, rows, cols, index + 1, word);
        boolean up = backtrackDfs(board, r - 1 , c, rows, cols, index + 1, word);
        boolean right = backtrackDfs(board, r, c + 1, rows, cols, index + 1, word);
        boolean left = backtrackDfs(board, r, c - 1, rows, cols, index + 1, word);


        board[r][c] = prev;

        return down || up || right || left;
    }


    public static void main(String[] args) {
        WordSearch wordSearch = new WordSearch();

        char[][] board = {
                {'A', 'B', 'C', 'E'},
                {'S', 'F', 'C', 'S'},
                {'A', 'D', 'E', 'E'},
        };

        System.out.println(wordSearch.exist(board, "ABCCED"));
        System.out.println(wordSearch.exist(board, "SEE"));
        System.out.println(wordSearch.exist(board, "ABCB"));
    }
}
