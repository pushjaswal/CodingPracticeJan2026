package org.example.waymo.previoslyasked;

import java.util.*;

/**
 * Q23: Count Squares from Line Segments (Waymo Question!)
 *
 * Count axis-aligned squares formed by line segments
 */
public class CountSquares {

    public int countSquares(int[][] segments) {
        if (segments == null || segments.length < 4) {
            return 0;
        }

        // Separate horizontal and vertical segments
        Set<String> horizontal = new HashSet<>();
        Set<String> vertical = new HashSet<>();

        for (int[] seg : segments) {
            int x1 = seg[0], y1 = seg[1];
            int x2 = seg[2], y2 = seg[3];

            if (y1 == y2) {
                // Horizontal segment
                int minX = Math.min(x1, x2);
                int maxX = Math.max(x1, x2);
                horizontal.add(minX + "," + y1 + "," + maxX);
            } else if (x1 == x2) {
                // Vertical segment
                int minY = Math.min(y1, y2);
                int maxY = Math.max(y1, y2);
                vertical.add(x1 + "," + minY + "," + maxY);
            }
        }

        int count = 0;

        // Try each horizontal segment as a potential bottom edge
        for (String h : horizontal) {
            String[] parts = h.split(",");
            int x1 = Integer.parseInt(parts[0]);
            int y = Integer.parseInt(parts[1]);
            int x2 = Integer.parseInt(parts[2]);

            int sideLength = x2 - x1;

            // Check if we can form a square with this as bottom edge
            String top = x1 + "," + (y + sideLength) + "," + x2;
            String left = x1 + "," + y + "," + (y + sideLength);
            String right = x2 + "," + y + "," + (y + sideLength);

            if (horizontal.contains(top) &&
                    vertical.contains(left) &&
                    vertical.contains(right)) {
                count++;
            }
        }
        System.out.println(vertical);
        System.out.println(horizontal);
        return count;
    }



    public static void main(String[] args) {
        CountSquares solution = new CountSquares();

        // Test 1: Simple 1×1 square
        System.out.println("Test 1: " + solution.countSquares(new int[][]{
                {0,0,1,0},  // bottom
                {0,1,1,1},  // top
                {0,0,0,1},  // left
                {1,0,1,1}   // right
        })); // Expected: 1

        // Test 2: Incomplete square
        System.out.println("Test 2: " + solution.countSquares(new int[][]{
                {0,0,1,0},  // bottom
                {0,1,1,1},  // top
                {0,0,0,1}   // left only
        })); // Expected: 0

        // Test 3: Two different sized squares
        System.out.println("Test 3: " + solution.countSquares(new int[][]{
                {0,0,1,0}, {0,1,1,1}, {0,0,0,1}, {1,0,1,1},  // 1×1 square
                {0,0,2,0}, {0,2,2,2}, {0,0,0,2}, {2,0,2,2}   // 2×2 square
        })); // Expected: 2

        // Test 4: 2×2 grid (4 small squares)
        System.out.println("Test 4: " + solution.countSquares(new int[][]{
                {0,0,1,0}, {1,0,2,0}, {0,1,1,1}, {1,1,2,1}, {0,2,1,2}, {1,2,2,2},
                {0,0,0,1}, {0,1,0,2}, {1,0,1,1}, {1,1,1,2}, {2,0,2,1}, {2,1,2,2}
        })); // Expected: 4

        // Test 5: No squares
        System.out.println("Test 5: " + solution.countSquares(new int[][]{
                {0,0,1,0},
                {0,0,0,1}
        })); // Expected: 0

        // Test 6: 3×3 grid
        System.out.println("Test 6: " + solution.countSquares(new int[][]{
                // Horizontal segments
                {0,0,1,0}, {1,0,2,0}, {2,0,3,0},
                {0,1,1,1}, {1,1,2,1}, {2,1,3,1},
                {0,2,1,2}, {1,2,2,2}, {2,2,3,2},
                {0,3,1,3}, {1,3,2,3}, {2,3,3,3},
                // Vertical segments
                {0,0,0,1}, {0,1,0,2}, {0,2,0,3},
                {1,0,1,1}, {1,1,1,2}, {1,2,1,3},
                {2,0,2,1}, {2,1,2,2}, {2,2,2,3},
                {3,0,3,1}, {3,1,3,2}, {3,2,3,3}
        })); // Expected: 9 (nine 1×1 squares)
    }
}