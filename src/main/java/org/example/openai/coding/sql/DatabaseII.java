package org.example.openai.coding.sql;

import java.util.*;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;

public class DatabaseII {

    // Storage: Table -> RowID -> {Col, Val}
    private final Map<String, Map<String, Map<String, Object>>> tables = new ConcurrentHashMap<>();
    // Index: Table -> ColID -> SortedValue -> Set<RowID>
    private final Map<String, Map<String, NavigableMap<Comparable, Set<String>>>> index = new HashMap<>();

    public void insert(String table, String rowID, Map<String, Object> colValueMap) {

        tables.computeIfAbsent(table, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(rowID, k -> new ConcurrentHashMap<>()).putAll(colValueMap);

        for(Entry<String, Object> entry: colValueMap.entrySet()) {
            String col = entry.getKey();
            Object value = entry.getValue();

            if(value instanceof Comparable) {
                index.computeIfAbsent(table, k -> new ConcurrentHashMap<>())
                        .computeIfAbsent(col, k -> new ConcurrentSkipListMap<>())
                        .computeIfAbsent((Comparable) value, k -> ConcurrentHashMap.newKeySet()).add(rowID);
            }
        }
    }

    public List<Map<String, Object>> select(String table, String colID, String operator, Comparable val) {
        if(!index.containsKey(table) || !index.get(table).containsKey(colID)) return Collections.emptyList();
        Set<String> rowIDs = getMatchingRowIds(table, new Condition(colID, operator, val));

        List<Map<String, Object>> result = new ArrayList<>();
        Map<String, Map<String, Object>> tableData = tables.get(table);
        for(String id: rowIDs) {
            if (tableData.containsKey(id)) result.add(tableData.get(id));
        }

        return result;
    }

    public List<Map<String, Object>> select(String table, String colID, String operator,
                                            Comparable val, String sortCol, boolean isAsc) {

        List<Map<String, Object>> result = select(table, colID, operator, val);

        if(sortCol != null) {
            result.sort((row1, row2) -> {
                Comparable v1 = (Comparable) row1.get(sortCol);
                Comparable v2 = (Comparable) row2.get(sortCol);
                if (v1 == null || v2 == null) return 0;
                return isAsc ? v1.compareTo(v2) : v2.compareTo(v1);
            });
        }
        return result;
    }

    public record Condition(String col, String operator, Comparable value) {}

    public List<Map<String, Object>> select(String table, List<Condition> conditions, String logic) {
        if(!tables.containsKey(table)) return Collections.emptyList();

        Set<String> resultRowIds = null;

        for(Condition cond: conditions) {
            Set<String> matchingRows = getMatchingRowIds(table, cond);

            if(resultRowIds == null) {
                resultRowIds = new HashSet<>(matchingRows);
            } else if (logic.equals("AND")) {
                resultRowIds.retainAll(matchingRows);
            } else {
                resultRowIds.addAll(matchingRows);
            }
        }

        if(resultRowIds == null) return Collections.emptyList();

        List<Map<String, Object>> result = new ArrayList<>();
        Map<String, Map<String, Object>> tableData = tables.get(table);
        for(String rowId: resultRowIds) {
            if(tableData.containsKey(rowId)) {
                result.add(tableData.get(rowId));
            }
        }
        return result;
    }

    private Set<String> getMatchingRowIds(String table, Condition cond) {
        Set<String> rowIds = new HashSet<>();

        if (!index.containsKey(table) || !index.get(table).containsKey(cond.col())) {
            return rowIds;
        }

        NavigableMap<Comparable, Set<String>> colIndex = index.get(table).get(cond.col());

        switch (cond.operator()) {
            case "=" -> rowIds.addAll(colIndex.getOrDefault(cond.value(), Collections.emptySet()));
            case ">" -> colIndex.tailMap(cond.value(), false).values().forEach(rowIds::addAll);
            case ">=" -> colIndex.tailMap(cond.value(), true).values().forEach(rowIds::addAll);
            case "<" -> colIndex.headMap(cond.value(), false).values().forEach(rowIds::addAll);
            case "<=" -> colIndex.headMap(cond.value(), true).values().forEach(rowIds::addAll);
        }
        return rowIds;
    }

    public static void main(String[] args) {
        DatabaseII db = new DatabaseII();
        db.insert("users", "1", Map.of("name", "Alice", "age", 30));
        db.insert("users", "2", Map.of("name", "Bob", "age", 25));
        db.insert("users", "3", Map.of("name", "Charlie", "age", 35));
        // Test 1: Age > 25 (Expected: Alice (30), Charlie (35))
        System.out.println("Age > 25: " + db.select("users", "age", ">", 25, null, true));
        // Test 2: Age > 20, Order by Age ASC (Expected: Bob (25), Alice (30), Charlie (35))
        System.out.println("Ordered: " + db.select("users", "age", ">", 20, "age", true));

        // Setup
        db.insert("users", "1", Map.of("name", "Alice", "age", 30, "dept", "Eng"));
        db.insert("users", "2", Map.of("name", "Bob", "age", 25, "dept", "Eng"));
        db.insert("users", "3", Map.of("name", "Charlie", "age", 35, "dept", "Sales"));

        // AND: age > 25 AND dept = "Eng" → Only Alice
        List<Condition> andConds = List.of(
                new Condition("age", ">", 25),
                new Condition("dept", "=", "Eng")
        );
        System.out.println(db.select("users", andConds, "AND"));

        // OR: age > 30 OR dept = "Eng" → Alice, Bob, Charlie
        List<Condition> orConds = List.of(
                new Condition("age", ">", 30),
                new Condition("dept", "=", "Eng")
        );
        System.out.println(db.select("users", orConds, "OR"));
    }
}
