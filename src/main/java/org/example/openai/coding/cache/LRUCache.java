package org.example.openai.coding.cache;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.locks.ReentrantLock;

public class LRUCache<K, V> {

    private static class Node<K, V> {
        final K key;
        V value;
        Node<K, V> prev;
        Node<K, V> next;

        Node(){ this.key = null;}
        Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    private final Node<K, V> tail;
    private final Node<K, V> head;
    private final int capacity;
    private final Map<K, Node<K, V>> map;
    private final ReentrantLock lock = new ReentrantLock();


    public LRUCache(int capacity) {
        this.capacity = capacity;
        this.head = new Node<>();
        this.tail = new Node<>();
        this.map = new HashMap<>();
        head.next = tail;
        tail.prev = head;
    }

    public V get(K key) {
        lock.lock();
        try {
            Node<K, V> node = map.get(key);
            if(node == null) return null;
            removeNode(node);
            addToFront(node);
            return node.value;
        } finally {
            lock.unlock();
        }
    }

    public void put(K key, V value) {
        lock.lock();

        try {
            Node<K, V> node = map.get(key);
            if (node != null) {
                node.value = value;
                moveToFront(node);     // Move to front
                return;               // Done!
            }

            if (map.size() >= capacity) {
                evictLRU();
            }

            // Create New
            Node<K, V> newNode = new Node<>(key, value);
            map.put(key, newNode);
            addToFront(newNode);
        } finally {
            lock.unlock();
        }
    }

    private void moveToFront(Node<K, V> node) {
        removeNode(node);
        addToFront(node);
    }

    private void removeNode(Node<K, V> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    private void addToFront(Node<K, V> node) {
        node.next = head.next;
        node.next.prev = node;
        node.prev = head;
        head.next = node;
    }

    private void evictLRU() {
        Node<K, V> lru = tail.prev;
        if (lru != head) { // Ensure we don't evict the sentinel
            removeNode(lru);
            map.remove(lru.key);
        }
    }
}
