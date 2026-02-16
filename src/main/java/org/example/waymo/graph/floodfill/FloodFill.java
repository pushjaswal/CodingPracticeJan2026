package org.example.waymo.graph.floodfill;

import java.util.Arrays;

public class FloodFill {

    public int[][] floodFill(int[][] image, int sr, int sc, int newColor) {
        if (image == null || image.length == 0) return image;

        if(newColor == image[sr][sc]) return image;

        int rows = image.length;
        int cols = image[0].length;

        dfs(image, sr, sc, rows, cols, image[sr][sc], newColor);

        return image;

    }

    private void dfs(int[][] image, int r, int c, int rows, int cols,
                     int originalColor, int newColor) {
        if (r < 0 || c < 0 || r >= rows || c >= cols || image[r][c] != originalColor) return;

        image[r][c] = newColor;

        dfs(image, r + 1, c, rows, cols, originalColor, newColor);
        dfs(image, r - 1, c, rows, cols, originalColor, newColor);
        dfs(image, r, c + 1, rows, cols, originalColor, newColor);
        dfs(image, r, c - 1, rows, cols, originalColor, newColor);
    }

    public static void main(String[] args) {
        FloodFill floodFill = new FloodFill();

        int[][] islands = {
                {0, 0, 0, 1, 0, 0, 0, 1},
                {0, 0, 1, 1, 1, 0, 0, 0},
                {0, 0, 1, 0, 1, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0, 0, 0},
                {1, 1, 0, 0, 0, 0, 0, 0}
        };

        System.out.println(Arrays.deepToString(
                floodFill.floodFill(islands, 0, 3, 2))
                .replace("], ", "],\n "));
    }
}
