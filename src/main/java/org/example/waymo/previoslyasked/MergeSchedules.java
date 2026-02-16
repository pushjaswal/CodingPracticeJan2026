package org.example.waymo.previoslyasked;

import org.example.linkedId.IntervalTree;

import java.util.*;

/**
 * Problem: Merge Schedules (Q4 - Actual Waymo Question)
 * Problem Statement:
 * I am representing schedules as lists of characters. So, for example, here is my morning: 'A' -> 'B' -> 'C'. This means that I have three events today, and they will occur in the order A then B then C. No information is given about the absolute time of the event.
 * Here is your schedule for the morning: 'X' -> 'A' -> 'B' -> 'Z'.
 * Since we both have the character B in our schedules, it means that we have the same event.
 * Write a function that takes in two schedules and returns a new, merged schedule for the day.
 * In our example, one correctly merged schedule might look like: 'X' -> 'A' -> 'B' -> 'C' -> 'Z'
 * Note how B only appears once.
 * Schedule 1: ['A', 'B', 'C']
 * Schedule 2: ['X', 'A', 'B', 'Z']
 *
 * Output: ['X', 'A', 'B', 'C', 'Z']
 * or      ['X', 'A', 'B', 'Z', 'C']  (both valid!)
 *
 * Explanation:
 * - X has no constraints (can go first)
 * - A comes after X (from schedule 2)
 * - B comes after A (both schedules)
 * - C comes after B (from schedule 1)
 * - Z comes after B (from schedule 2)
 *
 * Schedule 1: ['A', 'B']
 * Schedule 2: ['B', 'A']
 *
 * Output: [] or null or error
 *
 * Explanation: CONFLICT! (cycle)
 * - Schedule 1 says: A before B
 * - Schedule 2 says: B before A
 * - Impossible to merge!
 */
public class MergeSchedules {

    public List<Character> mergeSchedules(List<Character> schedule1, List<Character> schedule2) {

        if (schedule1 == null && schedule2 == null) return Collections.emptyList();
        if (schedule1 == null) return schedule2;
        if (schedule2 == null) return schedule1;

        Map<Character, Set<Character>> adj = new HashMap<>();
        Map<Character, Integer> indegrees = new HashMap<>();

        initializeAdjAndIndegree(schedule1, adj, indegrees);
        initializeAdjAndIndegree(schedule2, adj, indegrees);

        buildAdj(schedule1, adj, indegrees);
        buildAdj(schedule2, adj, indegrees);

        Queue<Character> queue = new LinkedList<>();
        for (Character event : indegrees.keySet()) {
            if (indegrees.get(event) == 0) queue.offer(event);
        }

        List<Character> result = new ArrayList<>();

        while (!queue.isEmpty()) {
            Character event = queue.poll();
            result.add(event);
            for (Character neighbor : adj.getOrDefault(event, Collections.emptySet())) {
                indegrees.put(neighbor, indegrees.get(neighbor) - 1);
                if (indegrees.get(neighbor) == 0) queue.offer(neighbor);
            }
        }

        return result.size() == indegrees.size() ? result : Collections.emptyList();
    }

    private static void initializeAdjAndIndegree(List<Character> schedule1, Map<Character, Set<Character>> adj, Map<Character, Integer> indegrees) {
        for(Character event: schedule1) {
            adj.putIfAbsent(event, new HashSet<>());
            indegrees.putIfAbsent(event, 0);
        }
    }

    private void buildAdj(List<Character> schedule, Map<Character, Set<Character>> adj, Map<Character, Integer> indegrees) {
        for (int i = 0; i < schedule.size() - 1; i++) {
            Character from = schedule.get(i);
            Character to = schedule.get(i + 1);
            if(adj.get(from).add(to)) {
                indegrees.put(to, indegrees.getOrDefault(to, 0) + 1);
            }

        }
    }

    public static void main(String[] args) {
        MergeSchedules solution = new MergeSchedules();

        // Test 1: Normal merge
        System.out.println("Test 1: " + solution.mergeSchedules(
                Arrays.asList('A', 'B', 'C'),
                Arrays.asList('X', 'A', 'B', 'Z')
        )); // Expected: [X, A, B, C, Z] or [X, A, B, Z, C]

        // Test 2: Conflict (cycle)
        System.out.println("Test 2: " + solution.mergeSchedules(
                Arrays.asList('A', 'B'),
                Arrays.asList('B', 'A')
        )); // Expected: []

        // Test 3: No overlap
        System.out.println("Test 3: " + solution.mergeSchedules(
                Arrays.asList('A', 'B'),
                Arrays.asList('C', 'D')
        )); // Expected: [A, B, C, D] or [C, D, A, B]

        // Test 4: Duplicate schedules
        System.out.println("Test 4: " + solution.mergeSchedules(
                Arrays.asList('A', 'B', 'C'),
                Arrays.asList('A', 'B', 'C')
        )); // Expected: [A, B, C]

        // Test 5: Single event
        System.out.println("Test 5: " + solution.mergeSchedules(
                List.of('A'),
                List.of('A')
        )); // Expected: [A]

        // Test 6: Empty schedules
        System.out.println("Test 6: " + solution.mergeSchedules(
                List.of(),
                Arrays.asList('A', 'B')
        )); // Expected: [A, B]
    }
}
