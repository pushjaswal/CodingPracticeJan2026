package org.example.waymo.stacks;

import java.util.Arrays;
import java.util.Date;
import java.util.Stack;

public class DailyTemperatures {

    // Time: O(N) | Space: O(N)
    public int[] dailyTemperatures(int[] temperatures) {
        if (temperatures == null || temperatures.length == 0) return new int[]{};
        int n = temperatures.length;
        Stack<Integer> stack = new Stack<>();
        int[] result = new int[n];
        for (int i = 0; i < n; i++) {
            while (!stack.isEmpty() && temperatures[stack.peek()] < temperatures[i]) {
                int prevIndex = stack.pop();
                result[prevIndex] = i - prevIndex;
            }
            stack.push(i);
        }
        return result;
    }

    public static void main(String[] args) {
        DailyTemperatures solution = new DailyTemperatures();

        // Test 1
        int[] temps1 = {73,74,75,71,69,72,76,73};
        System.out.println("Test 1: " + Arrays.toString(solution.dailyTemperatures(temps1)));
        // Expected: [1,1,4,2,1,1,0,0]

        // Test 2
        int[] temps2 = {30,40,50,60};
        System.out.println("Test 2: " + Arrays.toString(solution.dailyTemperatures(temps2)));
        // Expected: [1,1,1,0]

        // Test 3
        int[] temps3 = {30,60,90};
        System.out.println("Test 3: " + Arrays.toString(solution.dailyTemperatures(temps3)));
        // Expected: [1,1,0]

        // Test 4
        int[] temps4 = {89,62,70,58,47,47,46,76,100,70};
        System.out.println("Test 4: " + Arrays.toString(solution.dailyTemperatures(temps4)));
        // Expected: [8,1,5,4,3,2,1,1,0,0]
    }
}
