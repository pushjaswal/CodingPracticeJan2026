package org.example.waymo;

import java.util.*;

public class ScheduleMerger {
    public List<Character> mergeSchedules(List<Character> s1, List<Character> s2) {
        Map<Character, List<Character>> adj = new HashMap<>();
        Map<Character, Integer> inDegree = new HashMap<>();
        Set<Character> allNodes = new HashSet<>();

        // Helper to build the graph from a schedule
        buildGraph(s1, adj, inDegree, allNodes);
        buildGraph(s2, adj, inDegree, allNodes);

        // Kahn's Algorithm
        Queue<Character> queue = new LinkedList<>();
        for (char node : allNodes) {
            if (inDegree.getOrDefault(node, 0) == 0) {
                queue.offer(node);
            }
        }

        List<Character> result = new ArrayList<>();
        while (!queue.isEmpty()) {
            char curr = queue.poll();
            result.add(curr);

            if (adj.containsKey(curr)) {
                for (char neighbor : adj.get(curr)) {
                    inDegree.put(neighbor, inDegree.get(neighbor) - 1);
                    if (inDegree.get(neighbor) == 0) {
                        queue.offer(neighbor);
                    }
                }
            }
        }

        // Cycle Detection: If result size != unique nodes, merging is impossible
        if (result.size() != allNodes.size()) {
            throw new IllegalStateException("Conflict in schedules! Circular dependency detected.");
        }

        return result;
    }

    private void buildGraph(List<Character> schedule, Map<Character, List<Character>> adj,
                            Map<Character, Integer> inDegree, Set<Character> allNodes) {
        for (int i = 0; i < schedule.size(); i++) {
            char u = schedule.get(i);
            allNodes.add(u);
            if (i < schedule.size() - 1) {
                char v = schedule.get(i + 1);
                adj.computeIfAbsent(u, k -> new ArrayList<>()).add(v);
                inDegree.put(v, inDegree.getOrDefault(v, 0) + 1);
            }
        }
    }
}