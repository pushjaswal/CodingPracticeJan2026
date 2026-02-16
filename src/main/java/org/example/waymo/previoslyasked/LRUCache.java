package org.example.waymo.previoslyasked;

import java.util.HashMap;
import java.util.Map;

public class LRUCache {

    static class Node {
        int key;
        int value;
        Node next;
        Node prev;

        Node(int key, int value) {
            this.key = key;
            this.value = value;
        }

        @Override
        public String toString() {
            return "Node{" +
                    "key=" + key +
                    ", value=" + value +
                    '}';
        }
    }

    private final Map<Integer, Node> map;
    private final int capacity;
    private final Node head;
    private final Node tail;

    LRUCache(int capacity) {
        map = new HashMap<>();
        this.capacity = capacity;
        head = new Node(0, 0);
        tail = new Node(0, 0);
        head.next = tail;
        tail.prev = head;
    }


    public int get(int key) {
        Node node = map.get(key);
        if(node != null) {
            removeNode(node);
            addToFront(node);
            return node.value;
        }
        return -1;
    }

    private void removeNode(Node node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    public void put(int key, int value) {
        Node node = map.get(key);
        if(node != null) {
            node.value = value;
            map.put(key, node);
            removeNode(node);
            addToFront(node);
        } else {
            if(map.size() == capacity) evict();
            Node newNode = new Node(key, value);
            map.put(key, newNode);
            addToFront(newNode);
        }

    }

    private void evict() {
        System.out.println("Evicting: " + tail.prev.toString());
        map.remove(tail.prev.key);
        tail.prev = tail.prev.prev;
        tail.prev.next = tail;

    }

    private void addToFront(Node node) {
        Node headNext = head.next;
        head.next = node;
        node.prev = head;
        node.next = headNext;
        headNext.prev = node;

    }

    public static void main(String[] args) {
        // Test Example 1
        LRUCache lru = new LRUCache(2);

        lru.put(1, 1);

        lru.put(2, 2);

        System.out.println("get(1): " + lru.get(1));  // 1
        lru.put(3, 3);
        System.out.println("get(2): " + lru.get(2));  // -1
        lru.put(4, 4);
        System.out.println("get(1): " + lru.get(1));  // -1
        System.out.println("get(3): " + lru.get(3));  // 3
        System.out.println("get(4): " + lru.get(4));  // 4
    }
}
