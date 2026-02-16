package org.example.waymo.graph.connectedcomponents;

public class NumIslands {

    public int numIslands(char[][] grid) {
        if(grid == null || grid.length == 0) return 0;

        int m = grid.length;
        int n = grid[0].length;

        int ans = 0;
        for(int r = 0; r < m; r++) {
            for(int c = 0; c < n; c++) {
                if(grid[r][c] == '1') {
                    dfs(grid, r, c, m, n);
                    ans++;
                }
            }
        }

        return ans;
    }

    private void dfs(char[][] grid, int r, int c, int m, int n) {

        if(r < 0 || c < 0 || r >= m || c >= n) return;
        if(grid[r][c] != '1') return;

        grid[r][c] = '0';

        dfs(grid, r + 1, c, m, n);
        dfs(grid, r - 1, c, m, n);
        dfs(grid, r, c + 1, m, n);
        dfs(grid, r, c - 1, m, n);
        dfs(grid, r + 1, c + 1, m, n);
        dfs(grid, r - 1, c - 1, m, n);
        dfs(grid, r + 1, c - 1, m, n);
        dfs(grid, r - 1, c + 1, m, n);
    }

    public int numIslandsRedo(char[][] grid) {

        if (grid == null || grid.length == 0) return 0;

        int rows = grid.length;
        int cols = grid[0].length;

        int islands = 0;
        for(int r = 0; r < rows; r++) {
            for(int c = 0; c < cols; c++) {
                if(grid[r][c] == '1') {
                    dfsRedo(grid, r, c, rows, cols);
                    islands++;
                }
            }
        }

        return islands;
    }

    private void dfsRedo(char[][] grid, int r, int c, int rows, int cols) {

        if(r < 0 || c < 0 || r >= rows || c >= cols || grid[r][c] != '1') return;

        grid[r][c] = '0';

        dfsRedo(grid, r + 1, c, rows, cols);
        dfsRedo(grid, r - 1, c, rows, cols);
        dfsRedo(grid, r, c + 1, rows, cols);
        dfsRedo(grid, r, c - 1, rows, cols);
        dfsRedo(grid, r - 1, c - 1, rows, cols);
        dfsRedo(grid, r + 1, c + 1, rows, cols);
        dfsRedo(grid, r - 1, c + 1, rows, cols);
        dfsRedo(grid, r + 1, c - 1, rows, cols);
    }


    public static void main(String[] args) {
        NumIslands numIslands = new NumIslands();
        char[][] islands = {
                {'1','1','0','0','1','1'},
                {'1','1','0','0','1','0'},
                {'0','0','0','0','0','0'},
                {'0','0','1','0','0','0'},
                {'0','0','0','1','0','0'},
                {'0','0','0','0','0','0'}
        };

        System.out.println(numIslands.numIslands(islands));

        char[][] islands2 = {
                {'1','1','0','0','1','1'},
                {'1','1','0','0','1','0'},
                {'0','0','0','0','0','0'},
                {'0','0','1','0','0','0'},
                {'0','0','0','1','0','0'},
                {'0','0','0','0','0','0'}
        };

        System.out.println(numIslands.numIslandsRedo(islands2));
    }
}
