package org.example.openai.coding.day1_reboot;

import java.util.*;

/**
 * Day 1: Muscle Memory Reboot Task: Implement a Transactional Key-Value Store.
 *
 * Requirements: 1. set(key, value) 2. get(key) 3. delete(key) 4. begin() -
 * Starts a new transaction 5. commit() - Merges valid changes to the parent (or
 * main store) 6. rollback() - Discards current transaction changes
 *
 * FAILURE CONDITION TO WATCH: If I do: begin() -> set(A, 1) -> begin() ->
 * set(B, 2) -> commit() -> rollback() The value of B should be GONE (rollback
 * of parent should undo the committed child). The value of A should be GONE.
 */
public class KVStorePractice {

    // Main Store
    static class Node {
        String key;
        String value;
        Node prev;
        Node next;

        public Node(String key, String value) {
            this.key = key;
            this.value = value;
        }

        public Node() {

        }
    }
    private Map<String, String> store = new HashMap<>();
    private final Stack<Node> stack = new Stack<>();
    private static final String BEGIN = "begin";
    private final Node head;
    private final Node tail;

    KVStorePractice (){
        this.head = new Node();
        this.tail = new Node();
        head.next = tail;
        tail.prev = head;
    }

    // Transaction Stack? What data structure do you need here?
    // Hint: How do we track "undo" operations for the current transaction?
    public String get(String key) {
        return store.get(key);
    }

    public void set(String key, String value) {
        if (!stack.isEmpty()) {
            addNode(new Node(key, store.get(key)));
        }
        store.put(key, value);
    }

    public void delete(String key) {
        if (!stack.isEmpty()) {
            addNode(new Node(key, store.get(key)));
        }
        store.remove(key);
    }

    private void addNode(Node node) {
        node.prev = tail.prev;
        tail.prev.next = node;
        node.next = tail;
        tail.prev = node;
    }

    public void begin() {
        Node node = new Node(BEGIN, "");
        stack.push(node);
        Node previous = tail.prev;
        previous.next = node;
        node.prev = previous;
        node.next = tail;
        tail.prev = node;
    }

    public void commit() {
        Node top = null;
        if (!stack.isEmpty()) {
            top = stack.pop();
        }

        if(!stack.isEmpty() && top != null) {
            top.prev.next = top.next;
            top.next.prev = top.prev;
        } else {
            head.next = tail;
            tail.prev = head;
        }
    }

    public void rollback() {
        Node top = null;
        if (!stack.isEmpty()) {
            top = stack.pop();
        }
        Node curr = new Node();
        while (curr != top) {
            curr = tail.prev;
            store.put(curr.key, curr.value);
            curr = curr.prev;
        }
        if(top != null) {
            tail.prev = top.prev;
            top.prev.next = tail;
        }
    }

    public static void main(String[] args) {
        KVStorePractice kvStorePractice = new KVStorePractice();
        kvStorePractice.begin();
        kvStorePractice.set("1", "1");
        kvStorePractice.begin();
        kvStorePractice.set("1", "2");
        kvStorePractice.set("2", "2");
        kvStorePractice.delete("2");
        System.out.println(kvStorePractice.store);
        System.out.println(kvStorePractice.stack);
        kvStorePractice.commit();
        System.out.println(kvStorePractice.store);
        System.out.println(kvStorePractice.stack);

    }
}
