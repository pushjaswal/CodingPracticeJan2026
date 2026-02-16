package org.example.waymo;

import java.util.*;

public class CountLakes {

    int[][] dirs = {{1,0}, {0,1}, {-1,0}, {0,-1}};

    public int countLakes(char[][] image, int row, int col) {

        int m = image.length;
        int n = image[0].length;

        if(row < 0 || col < 0 || row >= m || col >= n || image[row][col] != 'X') return 0;

        boolean[][] island = new boolean[m][n];
        Set<String> waterCandidates = new HashSet<>();
        markIslandAndFindWater(image, row, col, m, n, island, waterCandidates);

        boolean[][] visited = new boolean[m][n];
        int lakes = 0;

        for(String key: waterCandidates) {
            String[] parts = key.split(",");
            int r = Integer.parseInt(parts[0]);
            int c = Integer.parseInt(parts[1]);

            if(!visited[r][c]) {
                if(isEnclosedLake(image, r, c, m, n, visited, island)) {
                    lakes++;
                }
            }
        }
        return lakes;
    }

    private boolean isEnclosedLake(char[][] image, int r, int c, int m, int n, boolean[][] visited, boolean[][] island) {

        Queue<int[]> queue = new LinkedList<>();
        queue.offer(new int[]{r, c});
        visited[r][c] = true;

        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            int currR = cell[0], currC = cell[1];

            for(int[] dir: dirs) {
                int nr = currR + dir[0], nc = currC + dir[1];

                if (nr < 0 || nc < 0 || nr >= m || nc >= n) return false;

                if (image[nr][nc] == 'X') {
                    if (island[nr][nc]) continue;
                    else return false;
                }

                if (image[nr][nc] == '.' && !visited[nr][nc]) {
                    visited[nr][nc] = true;
                    queue.offer(new int[]{nr, nc});
                }
            }
        }
        return true;
    }

    private void markIslandAndFindWater(char[][] image, int r, int c, int m,
                                        int n, boolean[][] island, Set<String> waterCandidates) {
        if(r < 0 || c < 0 || r >= m || c >= n || island[r][c] || image[r][c] != 'X') return;

        island[r][c] = true;

        for(int[] dir: dirs) {
            int nr = r + dir[0], nc = c + dir[1];
            if(nr >= 0 && nc >= 0 && nr < m && nc < n) {
                if(image[nr][nc] == '.') waterCandidates.add(nr + "," + nc);
                else markIslandAndFindWater(image, nr, nc, m, n, island, waterCandidates);
            }
        }
    }

    public static void main(String[] args) {

        CountLakes lakes = new CountLakes();
        char[][] image0 = {
                {'.','.','.','.','.','.','.'},
                {'.','.','.','.','.','.','.'},
                {'.','X','X','X','X','X','.'},
                {'.','X','.','X','.','X','.'},
                {'.','X','X','X','X','X','.'},
                {'.','X','.','X','.','X','.'},
                {'.','X','.','X','.','X','.'},
                {'.','X','X','X','X','X','.'},
                {'.','.','.','.','.','.','.'},
        };
        System.out.println(lakes.countLakes(image0, 2, 1));

        char[][] image1 = {
                {'.','.','.','.','.','.','.'},
                {'.','.','.','.','.','.','.'},
                {'.','X','X','X','.','.','.'},
                {'.','X','.','X','.','.','.'},
                {'.','X','X','X','.','.','.'},
                {'.','.','.','.','.','.','.'},
                {'.','.','.','.','.','.','.'},
                {'.','.','.','.','.','.','.'},
                {'.','.','.','.','.','.','.'},
        };
        System.out.println(lakes.countLakes(image1, 2, 1));

        char[][] image2 = {
                {'.','.','.','.','.','.','.'},
                {'.','.','.','.','.','.','.'},
                {'.','X','X','X','X','X','.'},
                {'.','X','.','.','.','X','.'},
                {'.','X','.','.','.','X','.'},
                {'.','.','.','.','.','X','.'},
                {'.','X','.','.','.','X','.'},
                {'.','X','X','X','X','X','.'},
                {'.','.','.','.','.','.','.'},
        };
        System.out.println(lakes.countLakes(image2, 2, 1));

        char[][] image3 = {
                {'.','.','.','.','.','.','.'},
                {'.','.','.','.','.','.','.'},
                {'.','X','X','X','X','X','.'},
                {'.','X','.','.','.','X','.'},
                {'.','X','.','.','.','X','.'},
                {'.','X','.','.','.','X','.'},
                {'.','X','.','.','.','X','.'},
                {'.','X','X','X','X','X','.'},
                {'.','.','.','.','.','.','.'},
        };
        System.out.println(lakes.countLakes(image2, 2, 1));
    }

}
