package org.example.openai.coding.keyvaluestore;

import java.util.Map;
import java.util.Stack;
import java.util.concurrent.ConcurrentHashMap;

public class KVStoreWIthDoublyLinkedList {

    private static class TransactionContext {
        final Stack<Node> transactionStack = new Stack<>();
        final Node head = new Node();
        final Node tail = new Node();

        TransactionContext() {
            head.next = tail;
            tail.prev = head;
        }
    }

    public static class Node {
        String key;
        String val;
        Node next;
        Node prev;

        Node() {}

        Node(String key, String val) {
            this.key = key;
            this.val = val;
        }
    }

    public record Pair(String key, String value){}

    private final Map<String, String> dataStoreMap;
    private final ThreadLocal<TransactionContext> context = ThreadLocal.withInitial(TransactionContext::new);


    private static final String BEGIN = "BEGIN";
    private static final String EMPTY = "EMPTY";

    public KVStoreWIthDoublyLinkedList() {
        this.dataStoreMap = new ConcurrentHashMap<>();
    }

    private void appendLog(Node node) {
        TransactionContext tx = context.get();

        node.prev = tx.tail.prev;
        node.next = tx.tail;
        tx.tail.prev.next = node;
        tx.tail.prev = node;
    }

    public void set(String key, String value) {
        TransactionContext tx = context.get();
        if(!tx.transactionStack.isEmpty()) {
            appendLog(new Node(key, dataStoreMap.get(key)));
        }
        dataStoreMap.put(key, value);
    }

    public String get(String key) {
        return dataStoreMap.get(key);
    }

    public void delete(String key) {
        TransactionContext tx = context.get();
        if(!tx.transactionStack.isEmpty()) {
            appendLog(new Node(key, dataStoreMap.get(key)));
        }
        dataStoreMap.remove(key);
    }

    public void begin() {
        TransactionContext tx = context.get();

        Node node = new Node(BEGIN, "");
        appendLog(node);
        tx.transactionStack.push(node);
    }

    public void commit() {
        TransactionContext tx = context.get();
        if(tx.transactionStack.isEmpty()) return;

        Node beginNode = tx.transactionStack.pop();

        beginNode.prev.next = beginNode.next;
        beginNode.next.prev = beginNode.prev;
    }

    public void rollback() {
        TransactionContext tx = context.get();

       if(tx.transactionStack.isEmpty()) return;

       Node beginNode = tx.transactionStack.pop();

       Node curr = tx.tail.prev;
       while (curr != beginNode) {
           if(curr.val == null || curr.val.equals(EMPTY)) {
               dataStoreMap.remove(curr.key);
           } else {
               dataStoreMap.put(curr.key, curr.val);
           }
           curr = curr.prev;
       }

       beginNode.prev.next = tx.tail;
        tx.tail.prev = beginNode.prev;
    }


    public static void main(String[] args) {
        KVStoreWIthDoublyLinkedList store = new KVStoreWIthDoublyLinkedList();
        store.set("A", "1");

        store.begin(); // <--- Parent Transaction

        store.begin(); // <--- Nested Transaction
        store.set("A", "2");
        store.set("B", "3");
        store.commit(); // Nested commit: Should merge changes to Parent

        System.out.println("After Nested Commit (Expect A=2): " + store.get("A"));

        store.rollback(); // Parent rollback: Should undo the nested changes!

        System.out.println("After Parent Rollback (Expect A=1): " + store.get("A"));
        System.out.println("After Parent Rollback (Expect B=null): " + store.get("B"));
    }
}
