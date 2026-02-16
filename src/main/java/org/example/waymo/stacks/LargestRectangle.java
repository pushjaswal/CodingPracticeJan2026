package org.example.waymo.stacks;

import java.util.Map;
import java.util.Stack;

public class LargestRectangle {

    public int largestRectangleArea(int[] heights) {
        if(heights == null || heights.length == 0) return 0;
        Stack<Integer> stack = new Stack<>();
        stack.push(-1);
        int n = heights.length;
        int max = 0;
        for(int i = 0; i < heights.length; i++) {
            while (stack.peek() != -1 && heights[stack.peek()] > heights[i]) {
                int height = heights[stack.pop()];
                int width = i - stack.peek() - 1;
                max = Math.max(max, height * width);
            }
            stack.push(i);
        }
        while (stack.peek() != -1) {
            int height = heights[stack.pop()];
            int width = n - stack.peek() - 1;
            max = Math.max(max, height * width);
        }
        return max;
    }

    public static void main(String[] args) {
        LargestRectangle solution = new LargestRectangle();

        System.out.println("Test 1: " + solution.largestRectangleArea(
                new int[]{2,1,5,6,2,3}
        )); // Expected: 10

        System.out.println("Test 2: " + solution.largestRectangleArea(
                new int[]{2,4}
        )); // Expected: 4

        System.out.println("Test 3: " + solution.largestRectangleArea(
                new int[]{2,1,2}
        )); // Expected: 3

        System.out.println("Test 4: " + solution.largestRectangleArea(
                new int[]{1}
        )); // Expected: 1

        System.out.println("Test 5: " + solution.largestRectangleArea(
                new int[]{5,4,1,2}
        )); // Expected: 8

        System.out.println("Test 6: " + solution.largestRectangleArea(
                new int[]{6,2,5,4,5,1,6}
        )); // Expected: 12
    }

}
