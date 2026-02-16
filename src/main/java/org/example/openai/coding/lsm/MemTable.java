package org.example.openai.coding.lsm;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

public class MemTable {

    private TreeMap<String, String> mutable = new TreeMap<>();
    private final int capacityItems;

    public MemTable(int capacityItems) {
        this.capacityItems = capacityItems;
    }

    public void put(String key, String value) {
        if(isFull()) {
            TreeMap<String, String> toFlush = mutable;
            mutable = new TreeMap<>();
            CompletableFuture.runAsync(() -> flushToDisk(toFlush));
        }
        mutable.put(key, value);

    }

    public String get(String key) {
        return mutable.get(key);
    }

    public boolean isFull() {
        return mutable.size() >=capacityItems;
    }

    public void flushToDisk(TreeMap<String, String> memTable) {
        String filename = "data-" + System.currentTimeMillis() + ".sst";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))) {
            for (var entry: memTable.entrySet()) {
                writer.write(entry.getKey() + "," + entry.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new RuntimeException();
        }
    }
}
