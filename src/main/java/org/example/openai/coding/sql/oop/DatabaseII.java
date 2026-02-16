package org.example.openai.coding.sql.oop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class DatabaseII {

    // 1. Data Models
    public record Row(String id, Map<String, Object> values) {

    }

    // 2. The Engine
    public static class Table {

        final String name;

        // STORAGE: O(1) Lookup
        private final Map<String, Row> rows = new HashMap<>();

        // INDEX: Column -> Value -> List of RowIDs
        private final Map<String, Map<Object, List<String>>> indexes = new HashMap<>();

        // LOCK: Fine-grained concurrency (Per-Table!)
        public final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

        public Table(String name) {
            this.name = name;
        }

        public void insert(Row row) {
            lock.writeLock().lock();
            try {
                rows.put(row.id(), row);

                // Maintain Indexes
                for (Map.Entry<String, Object> entry : row.values().entrySet()) {
                    indexes.computeIfAbsent(entry.getKey(), k -> new HashMap<>())
                            .computeIfAbsent(entry.getValue(), k -> new ArrayList<>())
                            .add(row.id());
                }
            } finally {
                lock.writeLock().unlock();
            }
        }

        public List<Row> select(String column, Object value) {
            lock.readLock().lock();
            try {
                if (!indexes.containsKey(column)) {
                    return Collections.emptyList();
                }

                List<String> ids = indexes.get(column).get(value);
                if (ids == null) {
                    return Collections.emptyList();
                }

                List<Row> result = new ArrayList<>();
                for (String id : ids) {
                    result.add(rows.get(id));
                }
                return result;
            } finally {
                lock.readLock().unlock();
            }
        }
    }

    // 3. The Orchestrator
    private final Map<String, Table> tables = new HashMap<>();

    public void createTable(String name) {
        tables.computeIfAbsent(name, Table::new);
    }

    public void insert(String tableName, Row row) {
        tables.computeIfAbsent(tableName, Table::new).insert(row);
    }

    public List<Row> select(String tableName, String column, Object value) {
        Table table = tables.get(tableName);
        if (table == null) {
            return Collections.emptyList();
        }
        return table.select(column, value);
    }
}
