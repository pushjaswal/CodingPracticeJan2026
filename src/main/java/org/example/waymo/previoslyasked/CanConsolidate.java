package org.example.waymo.previoslyasked;

import java.util.*;

/**
 * Consolidate Sequences (Actual Waymo Question)
 * Problem Statement:
 * A Waymo data scientist is working on a new algorithm to analyze user behavior. The algorithm takes multiple sequences of numbers as input, e.g.:
 * Sequence 1: [1, 2, 15, 8]
 * Sequence 2: [2, 4, 7, 8]
 * Goal: Create a single consolidated sequence of unique numbers that preserves the ordering of each input sequence.
 * For the above example: [1, 2, 4, 7, 15, 8] is a valid consolidation.
 * Another example:
 * Sequence 1: [1, 6, 4]
 * Sequence 2: [4, 1]
 * Here, it is NOT possible because:
 *
 * In Sequence 1: 1 comes before 4
 * In Sequence 2: 4 comes before 1
 * This creates a cycle/conflict!
 *
 * Constraints:
 *
 * Numbers are in range [1, 1e5]
 * There can be N sequences
 *
 * Return: true if consolidation is possible, false otherwise.
 */

public class CanConsolidate {

    public boolean canConsolidate(List<List<Integer>> sequences) {

        if(sequences == null || sequences.isEmpty()) return true;

        Map<Integer, Set<Integer>> adj = new HashMap<>();
        Map<Integer, Integer> indegrees = new HashMap<>();

        for(List<Integer> seq: sequences) {
            for(int num: seq) {
                adj.putIfAbsent(num, new HashSet<>());
                indegrees.putIfAbsent(num, 0);
            }
        }

        for(List<Integer> seq: sequences) {
            for(int i = 0; i < seq.size() - 1; i++) {
                int from = seq.get(i);
                int to = seq.get(i + 1);
                if(adj.get(from).add(to)){
                    indegrees.put(to, indegrees.getOrDefault(to, 0) + 1);
                }
            }
        }

        Queue<Integer> queue = new LinkedList<>();
        for(Map.Entry<Integer, Integer> indegree: indegrees.entrySet()) {
            if(indegree.getValue() == 0) queue.offer(indegree.getKey());
        }

        int processed = 0;
        while (!queue.isEmpty()) {
            int node = queue.poll();
            processed++;

            for(int neighbor: adj.get(node)) {
                indegrees.put(neighbor, indegrees.getOrDefault(neighbor, 0) - 1);
                if (indegrees.get(neighbor) == 0) queue.offer(neighbor);
            }
        }

        return processed == indegrees.size();
    }

    public static void main(String[] args) {
        CanConsolidate cc = new CanConsolidate();

        System.out.println("Test 1: " + cc.canConsolidate(
                List.of(List.of(1, 2, 15, 8), List.of(2, 4, 7, 8))
        )); // Expected: true

        System.out.println("Test 2: " + cc.canConsolidate(
                List.of(List.of(1, 6, 4), List.of(4, 1))
        )); // Expected: false (cycle)

        System.out.println("Test 3: " + cc.canConsolidate(
                List.of(List.of(1, 2, 3))
        )); // Expected: true

        System.out.println("Test 4: " + cc.canConsolidate(
                List.of(List.of(1, 2), List.of(1, 2))
        )); // Expected: true (duplicate edges)

        System.out.println("Test 5: " + cc.canConsolidate(
                List.of()
        )); // Expected: true (empty)

        System.out.println("Test 6: " + cc.canConsolidate(
                List.of(List.of(1, 2), List.of(3, 4))
        )); // Expected: true (disconnected)

        System.out.println("Test 7: " + cc.canConsolidate(
                List.of(List.of(1), List.of(2))
        )); // Expected: true (single nodes)
    }
}