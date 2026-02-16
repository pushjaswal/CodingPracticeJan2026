package org.example.waymo.previoslyasked;

import java.util.*;

public class BinaryStateTransition {

    // Solution 1: Optimal
    public int minOperationsBidirectional(String start, String target) {
        if (start.equals(target)) return 0;

        Set<String> beginSet = new HashSet<>();
        Set<String> endSet = new HashSet<>();
        Set<String> visited = new HashSet<>();

        beginSet.add(start);
        endSet.add(target);

        int level = 0;

        while (!beginSet.isEmpty() && !endSet.isEmpty()) {
            // Always expand smaller set
            if (beginSet.size() > endSet.size()) {
                Set<String> temp = beginSet;
                beginSet = endSet;
                endSet = temp;
            }

            Set<String> nextLevel = new HashSet<>();

            for (String curr : beginSet) {
                List<String> neighbors = getNextStates(curr);

                for (String next : neighbors) {
                    if (endSet.contains(next)) {
                        return level + 1;  // Meet in middle!
                    }

                    if (!visited.contains(next)) {
                        visited.add(next);
                        nextLevel.add(next);
                    }
                }
            }

            beginSet = nextLevel;
            level++;
        }

        return -1;
    }

    public static void main(String[] args) {
        BinaryStateTransition solution = new BinaryStateTransition();

        // Test 1
        System.out.println("Test 1: " + solution.minOperationsBidirectional("0100", "1001"));
        // Expected: 3

        // Test 2
        System.out.println("Test 2: " + solution.minOperationsBidirectional("10", "01"));
        // Expected: 1

        // Test 3
        System.out.println("Test 3: " + solution.minOperationsBidirectional("111", "000"));
        // Expected: 3

        // Test 4
        System.out.println("Test 4: " + solution.minOperationsBidirectional("0000", "1111"));
        // Expected: 4

        // Test 5
        System.out.println("Test 5: " + solution.minOperationsBidirectional("101", "101"));
        // Expected: 0

        // Test 6
        System.out.println("Test 6: " + solution.minOperationsBidirectional("00", "11"));
        // Expected: 2

        // Test 7 - Longer string
        System.out.println("Test 7: " + solution.minOperationsBidirectional("0101", "1010"));
        // Expected: 4 (swap all adjacent pairs)
    }

    // Solution 2: less optimal
    public int minOperations(String start, String target) {
        // Edge case: already at target
        if (start.equals(target)) {
            return 0;
        }

        int n = start.length();

        // BFS
        Queue<String> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();

        queue.offer(start);
        visited.add(start);

        int operations = 0;

        while (!queue.isEmpty()) {
            int size = queue.size();
            operations++;

            // Process all states at current level
            for (int i = 0; i < size; i++) {
                String curr = queue.poll();

                // Generate all possible next states
                List<String> nextStates = getNextStates(curr);

                for (String next : nextStates) {
                    if (next.equals(target)) {
                        return operations;
                    }

                    if (!visited.contains(next)) {
                        visited.add(next);
                        queue.offer(next);
                    }
                }
            }
        }

        return -1;  // Cannot reach target
    }

    private List<String> getNextStates(String state) {
        List<String> nextStates = new ArrayList<>();
        int n = state.length();
        char[] chars = state.toCharArray();

        // Operation 1: Flip each bit
        for (int i = 0; i < n; i++) {
            char[] newChars = chars.clone();
            newChars[i] = (newChars[i] == '0') ? '1' : '0';
            nextStates.add(new String(newChars));
        }

        // Operation 2: Swap adjacent bits
        for (int i = 0; i < n - 1; i++) {
            char[] newChars = chars.clone();
            // Swap i and i+1
            char temp = newChars[i];
            newChars[i] = newChars[i + 1];
            newChars[i + 1] = temp;
            nextStates.add(new String(newChars));
        }

        return nextStates;
    }
}
