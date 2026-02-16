package org.example.openai.coding.keyvaluestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

public class KVStore {

    public record Pair(String key, String value){}

    private final Map<String, String> dataStoreMap;
    private final Stack<Pair> dataStoreLog;

    private static final String BEGIN = "BEGIN";
    private static final String EMPTY = "EMPTY";

    public KVStore() {
        this.dataStoreMap = new HashMap<>();
        this.dataStoreLog = new Stack<>();
    }

    public void set(String key, String value) {
        if(!dataStoreLog.isEmpty()) {
            dataStoreLog.push(new Pair(key, dataStoreMap.getOrDefault(key, EMPTY)));
        }
        dataStoreMap.put(key, value);
    }

    public String get(String key) {
        return dataStoreMap.get(key);
    }

    public void delete(String key) {
        if(!dataStoreLog.isEmpty()) {
            dataStoreLog.push(new Pair(key, dataStoreMap.get(key)));
        }
        dataStoreMap.remove(key);
    }

    public void begin() {
        dataStoreLog.push(new Pair(BEGIN, ""));
    }

    public void commit() {
        Stack<Pair> localStore = new Stack<>();
        while (!dataStoreLog.isEmpty() && !dataStoreLog.peek().key().equals(BEGIN)) {
            localStore.push(dataStoreLog.pop());
        }
        if (!dataStoreLog.isEmpty() && dataStoreLog.peek().key().equals(BEGIN)) {
            dataStoreLog.pop();
        }
        if (!dataStoreLog.isEmpty()) {
            while (!localStore.isEmpty()) {
                dataStoreLog.push(localStore.pop());
            }
        }
    }

    public void rollback() {
        while (!dataStoreLog.isEmpty() && !dataStoreLog.peek().key().equals(BEGIN)) {
            var entry = dataStoreLog.pop();
            if (entry.value().equals(EMPTY)) {
                dataStoreMap.remove(entry.key());
            } else {
                dataStoreMap.put(entry.key(), entry.value());
            }

        }
        if (!dataStoreLog.isEmpty() && dataStoreLog.peek().key().equals(BEGIN)) {
            dataStoreLog.pop();
        }
    }

    public static void main(String[] args) {
        KVStore store = new KVStore();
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
