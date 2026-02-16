package org.example.openai.coding.sql;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Database {

    // Schema: TableName -> RowID
    //                        |
    //                        -> Column -> Value
    // Use ConcurrentHashMap for thread safety
    private final Map<String, Map<String, Map<String, Object>>> tables = new ConcurrentHashMap<>();
    // Use a Set for the index to get O(1) removal
    // Index: TableName -> ColumnName
    //                       |
    //                       -> IndexedValue -> Set<RowIDs>
    private final Map<String, Map<String, Map<Object, Set<String>>>> index = new ConcurrentHashMap<>();

    public void insert(String table, String id, Map<String, Object> values) {
        tables.computeIfAbsent(table, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(id, k -> new ConcurrentHashMap<>()).putAll(values);

        for (var entry : values.entrySet()) {
            index.computeIfAbsent(table, k -> new ConcurrentHashMap<>())
                    .computeIfAbsent(entry.getKey(), k -> new ConcurrentHashMap<>())
                    .computeIfAbsent(entry.getValue(), k -> ConcurrentHashMap.newKeySet())
                    .add(id);
        }
    }

    public void update(String table, String id, Map<String, Object> values) {
        Map<String, Object> row = tables.getOrDefault(table, Collections.emptyMap()).get(id);
        if (row == null) {
            return;
        }

        for (var entry : values.entrySet()) {
            String col = entry.getKey();
            Object newValue = entry.getValue();
            Object oldValue = row.put(col, newValue);

            // Update index only if value changed
            if (!Objects.equals(oldValue, newValue)) {
                removeFromIndex(table, col, oldValue, id);
                addToIndex(table, col, newValue, id);
            }
        }
    }

    private void addToIndex(String table, String col, Object val, String id) {
        index.computeIfAbsent(table, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(col, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(val, k -> ConcurrentHashMap.newKeySet())
                .add(id);
    }

    private void removeFromIndex(String table, String col, Object val, String id) {
        var colIdx = index.getOrDefault(table, Collections.emptyMap()).get(col);
        if (colIdx != null) {
            Set<String> ids = colIdx.get(val);
            if (ids != null) {
                ids.remove(id);
                if (ids.isEmpty()) {
                    colIdx.remove(val);
                }
            }
        }
    }

    public List<Map<String, Map<String, Object>>> select(String table, String column, Object value) {
        Set<String> rowIds = index.getOrDefault(table, Collections.emptyMap())
                .getOrDefault(column, Collections.emptyMap())
                .getOrDefault(value, Collections.emptySet());

        if (rowIds.isEmpty()) {
            return Collections.emptyList();
        }

        List<Map<String, Map<String, Object>>> result = new ArrayList<>();
        Map<String, Map<String, Object>> tableData = tables.get(table);

        for (String rowId : rowIds) {
            Map<String, Object> row = tableData.get(rowId);
            if (row != null) {
                // Defensive copy for safety
                result.add(Collections.singletonMap(rowId, new HashMap<>(row)));
            }
        }
        return result;
    }

    public static void main(String[] args) {
        Database database = new Database();
        database.insert("table1", "1",
                Map.of(
                        "col1", "value1",
                        "col2", "value2"
                )
        );
        database.insert("table1", "2",
                Map.of(
                        "col1", "value1",
                        "col2", "value2"
                )
        );

        System.out.println(database.tables);
        System.out.println(database.index);

        database.update("table1", "1",
                Map.of(
                        "col1", "value3"
                )
        );

        database.update("table1", "2",
                Map.of(
                        "col1", "value3"
                )
        );

        System.out.println(database.tables);
        System.out.println(database.index);
        System.out.println(database.select("table1", "col1", "value3"));
    }
}
