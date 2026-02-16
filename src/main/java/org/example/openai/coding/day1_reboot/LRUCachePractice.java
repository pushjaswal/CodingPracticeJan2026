package org.example.openai.coding.day1_reboot;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Day 1: Muscle Memory Reboot (Part 2) Task: Implement a Thread-Safe LRU Cache.
 *
 * Requirements: 1. Capacity constrained. Evict Least Recently Used when full.
 * 2. O(1) get and put. 3. Thread Safe (multiple threads acting on it).
 *
 * Challenge: - Why ReentrantLock instead of synchronized? - Can you reuse the
 * node concept from the KV Store?
 */
public class LRUCachePractice<K, V> {

    private final int capacity;
    private final Map<K, Node<K, V>> map;
    private final Node<K, V> head;
    private final Node<K, V> tail;
    private final ReentrantLock lock = new ReentrantLock();

    public LRUCachePractice(int capacity) {
        this.capacity = capacity;
        this.map = new HashMap<>();

        // Initialize Sentinels
        this.head = new Node<>(null, null);
        this.tail = new Node<>(null, null);
        head.next = tail;
        tail.prev = head;
    }

    public V get(K key) {
        lock.lock();
        try {
            Node<K, V> node = map.get(key);
            if (node != null) {
                removeNode(node);
                addToFront(node);
                return node.value;
            }
            return null;
        } finally {
            lock.unlock();
        }
    }

    public void put(K key, V value) {
        lock.lock();
        try {
            Node<K, V> node = map.get(key);
            if (node != null) {
                removeNode(node);
                addToFront(node);
                node.value = value;
            } else {
                node = new Node<>(key, value);
                map.put(key, node);
                addToFront(node);
            }
            if (map.size() > capacity) {
                Node<K,V> nodeToRemove = tail.prev;
                removeNode(nodeToRemove);
                map.remove(nodeToRemove.key);
            }
        } finally {
            lock.unlock();
        }
    }

    // Helper to facilitate "Move to Front"
    private void removeNode(Node<K, V> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    // Helper to add node just after head
    private void addToFront(Node<K, V> node) {
        node.next = head.next;
        node.prev = head;
        head.next.prev = node;
        head.next = node;
    }

    static class Node<K, V> {

        K key;
        V value;
        Node<K, V> prev;
        Node<K, V> next;

        Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    public static void main(String[] args) {
        LRUCachePractice<Integer, String> cache = new LRUCachePractice<>(2);
        cache.put(1, "A");
        cache.put(2, "B");
        System.out.println(cache.get(1)); // Marks 1 as MRU. Cache: [1, 2]

        cache.put(3, "C"); // Evicts 2 (LRU). Cache: [3, 1]

        System.out.println(cache.get(2)); // Should be null
        System.out.println(cache.get(3)); // Should be "C"
        System.out.println(cache.get(1)); // Should be "A"
    }
}
