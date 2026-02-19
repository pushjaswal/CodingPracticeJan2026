package org.example.salesforce;

import java.util.*;

public class CollectCoins {

    public int collectTheCoins(int[] coins, int[][] edges) {
        if(coins == null || edges == null) return -1;

        int n = coins.length;
        Set<Integer>[] graph = new Set[n];
        for(int i = 0; i < n; i++) graph[i] = new HashSet<>();

        for(int[] edge: edges) {
            graph[edge[0]].add(edge[1]);
            graph[edge[1]].add(edge[0]);
        }

        Queue<Integer> queue = new LinkedList<>();
        for(int i = 0; i < n; i++) {
            if (graph[i].size() == 1 && coins[i] == 0) queue.offer(i);
        }

        while (!queue.isEmpty()) {
            int node = queue.poll();
            for(int neighbor: graph[node]) {
                graph[neighbor].remove(node);
                if(graph[neighbor].size() == 1 && coins[neighbor] == 0) queue.offer(neighbor);
            }
            graph[node].clear();
        }

        for(int layer = 0; layer < 2; layer++) {
            List<Integer> leaves = new ArrayList<>();
            for(int i = 0; i < n; i++) {
                if(graph[i].size() == 1) leaves.add(i);
            }
            for(int leaf: leaves) {
                for(int neighbor: graph[leaf]) {
                    graph[neighbor].remove(leaf);
                }
                graph[leaf].clear();
            }
        }

        int edgeCount = 0;
        for (int i = 0; i < n; i++) edgeCount += graph[i].size();
        edgeCount /= 2;

        return edgeCount * 2;
    }
}
