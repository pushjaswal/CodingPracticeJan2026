package org.example.sql;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.openai.coding.sql.Database;
import org.junit.jupiter.api.Test;

class DatabaseTest {

    @Test
    void testInsertAndSelect() {
        Database db = new Database();
        db.insert("users", "1", Map.of("name", "Alice", "age", 30));
        db.insert("users", "2", Map.of("name", "Bob", "age", 25));

        List<Map<String, Map<String, Object>>> results = db.select("users", "age", 30);
        assertEquals(1, results.size());
        assertEquals("Alice", results.get(0).get("1").get("name"));
    }

    @Test
    void testUpdateMaintainsIndex() {
        Database db = new Database();
        db.insert("users", "1", new HashMap<>(Map.of("name", "Alice", "age", 30)));

        // Update age 30 -> 31
        db.update("users", "1", Map.of("age", 31));

        // Search for old age (should be empty)
        assertEquals(0, db.select("users", "age", 30).size());

        // Search for new age (should find it)
        assertEquals(1, db.select("users", "age", 31).size());
    }

    @Test
    void testIndexIsolation() {
        Database db = new Database();
        db.insert("users", "1", Map.of("name", "Alice"));
        db.insert("products", "p1", Map.of("name", "Alice")); // Same name, different table

        // Select from users should NOT return product
        List<Map<String, Map<String, Object>>> results = db.select("users", "name", "Alice");
        assertEquals(1, results.size());
        assertTrue(results.get(0).containsKey("1"));
        assertFalse(results.get(0).containsKey("p1"));
    }

    @Test
    void testImmutability() {
        Database db = new Database();
        db.insert("users", "1", new HashMap<>(Map.of("name", "Alice")));

        List<Map<String, Map<String, Object>>> results = db.select("users", "name", "Alice");
        Map<String, Object> row = results.get(0).get("1");

        // Try to corrupt DB by modifying result
        try {
            row.put("hack", true);
        } catch (UnsupportedOperationException e) {
            // If it throws, that's good! (Immutable map)
            return;
        }

        // Verify DB is NOT corrupted
        // Use a fresh select to check internal state
        Map<String, Object> freshRow = db.select("users", "name", "Alice").get(0).get("1");
        assertFalse(freshRow.containsKey("hack"), "Database internal state was modified by external code!");
    }
}
