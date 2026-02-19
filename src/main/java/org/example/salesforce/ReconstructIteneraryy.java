package org.example.salesforce;

import java.util.*;

public class ReconstructIteneraryy {

    public List<String> findItinerary(List<List<String>> tickets) {

        Map<String, PriorityQueue<String>> adj = new HashMap<>();

        for(List<String> ticket: tickets) {
            String from = ticket.get(0);
            String to = ticket.get(1);
            adj.computeIfAbsent(from, k -> new PriorityQueue<>()).offer(to);
        }

        List<String> result = new ArrayList<>();
        dfs(adj, "JFK", result);

        Collections.reverse(result);

        return result;
    }

    private void dfs(Map<String, PriorityQueue<String>> adj, String airport, List<String> result) {

        PriorityQueue<String> destinations = adj.get(airport);

        while(destinations != null && !destinations.isEmpty()) {
            String next = destinations.poll();
            dfs(adj, next, result);
        }

        result.add(airport);
    }
}
