package org.example.linkedId;

import java.util.*;

public class RankBasedCache {

    /**
         * Rank Based Cache
         * Implement a rank based cache. A rank based cache is a cache with a specific capacity that has static
         * & distinct ranks (integers) associated with it. If the item exists in the cache, return it (no need
         * to update the rank since it is static). You evict the item with lowest rank from the cache.
         */

    record Entry(int rank, int value) { }
    private final Map<Integer, Entry> storage;
    // rank -> keys
    private final TreeMap<Integer, Set<Integer>> rankToKey;
    private int capacity = 0;

    RankBasedCache(int capacity) {
        this.capacity = capacity;
        storage = new HashMap<>();
        rankToKey = new TreeMap<>();
    }

    // time: O(logN)
    public void set(int key, int val, int rank) {
        Entry oldEntry = storage.get(key);
        if(oldEntry != null) {
            int oldRank = oldEntry.rank;
            Set<Integer> keys = rankToKey.get(oldRank);
            keys.remove(key);
            if(keys.isEmpty()) rankToKey.remove(oldRank);
        } else if(storage.size() >= capacity) evict();

        storage.put(key, new Entry(rank, val));
        rankToKey.computeIfAbsent(rank, k -> new HashSet<>()).add(key);
    }

    private void evict() {
        Map.Entry<Integer, Set<Integer>> entry = rankToKey.firstEntry();
        Set<Integer> keys = entry.getValue();

        int keyToEvict = keys.iterator().next();
        storage.remove(keyToEvict);
        keys.remove(keyToEvict);

        if(keys.isEmpty()) {
            rankToKey.remove(entry.getKey());
        }
    }

    // time: O(1)
    public Integer get(int key) {
        Entry entry = storage.get(key);
        return entry == null ? null : entry.value;
    }

    public static void main(String[] args) {

        RankBasedCache cache = new RankBasedCache(2);
        System.out.println("Storage: " + cache.storage);
        System.out.println("Ranks: " + cache.rankToKey);

        cache.set(1, 100, 5);
        System.out.println("Storage: " + cache.storage);
        System.out.println("Ranks: " + cache.rankToKey);

        cache.set(2, 200, 7);
        System.out.println("Storage: " + cache.storage);
        System.out.println("Ranks: " + cache.rankToKey);


        // Update key 1's rank
        cache.set(1, 999, 9);
        System.out.println("Storage: " + cache.storage);
        System.out.println("Ranks: " + cache.rankToKey);

        cache.set(1, 100, 5);
        System.out.println("Storage: " + cache.storage);
        System.out.println("Ranks: " + cache.rankToKey);

        cache.set(2, 200, 7);
        System.out.println("Storage: " + cache.storage);
        System.out.println("Ranks: " + cache.rankToKey);

        cache.set(3, 300, 9);
        System.out.println("Storage: " + cache.storage);
        System.out.println("Ranks: " + cache.rankToKey);

        // Verify rank 5 is removed from rankToKey

        cache.set(1, 100, 5);
        System.out.println("Storage: " + cache.storage);
        System.out.println("Ranks: " + cache.rankToKey);

        cache.set(2, 200, 5);  // Same rank!
        System.out.println("Storage: " + cache.storage);
        System.out.println("Ranks: " + cache.rankToKey);

        cache.set(3, 300, 7);
        System.out.println("Storage: " + cache.storage);
        System.out.println("Ranks: " + cache.rankToKey);

        // Verify rank 5 is cleaned up from rankToKey
        // (You'd need to add a method to check this, or use reflection)
    }


}



