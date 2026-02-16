package org.example.waymo.previoslyasked;

import java.util.*;

// Time: O(2^N) | Space: O(2^N)
public class RemoveInvalidParentheses {
    public List<String> removeInvalidParentheses(String s) {
        List<String> result = new ArrayList<>();
        if (s == null) return result;

        Queue<String> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();

        queue.offer(s);
        visited.add(s);

        boolean foundLevel = false;

        while (!queue.isEmpty()) {
            int size = queue.size();
            // Process the current "level"
            for (int i = 0; i < size; i++) {
                String curr = queue.poll();

                if (isValid(curr)) {
                    result.add(curr);
                    foundLevel = true;
                }

                // If we haven't found a valid string yet, keep generating next level
                if (!foundLevel) {
                    for (int j = 0; j < curr.length(); j++) {
                        // We only remove parentheses, ignore letters
                        if (curr.charAt(j) != '(' && curr.charAt(j) != ')') continue;

                        String next = curr.substring(0, j) + curr.substring(j + 1);
                        if (!visited.contains(next)) {
                            visited.add(next);
                            queue.offer(next);
                        }
                    }
                }
            }
            // Once we find a valid string at this level, we don't look at the next level
            if (foundLevel) break;
        }

        return result;
    }

    private boolean isValid(String s) {
        int count = 0;
        for (char c : s.toCharArray()) {
            if (c == '(') count++;
            if (c == ')') {
                count--;
                if (count < 0) return false;
            }
        }
        return count == 0;
    }
}