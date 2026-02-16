package org.example.keyvaluestore.timekv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.example.openai.coding.keyvaluestore.timekv.TimeBasedKVStore;
import org.junit.jupiter.api.Test;

class TimeBasedKVStoreTest {

    @Test
    void testBasic() {
        TimeBasedKVStore kv = new TimeBasedKVStore();
        kv.set("foo", "bar", 1);

        assertEquals("bar", kv.get("foo", 1)); // Exact match
        assertEquals("bar", kv.get("foo", 3)); // Future, should return latest <= 3 (which is 1)

        kv.set("foo", "baz", 4);
        assertEquals("baz", kv.get("foo", 4)); // Exact match
        assertEquals("baz", kv.get("foo", 5)); // Future, returns latest <= 5 (which is 4)

        // Test "Past" query (before any insert)
        assertEquals("", kv.get("foo", 0)); // No value <= 0
        assertNull(kv.get("unknown", 5)); // Key not found
    }

    @Test
    void testStrictlyIncreasing() {
        TimeBasedKVStore kv = new TimeBasedKVStore();
        kv.set("love", "high", 10);
        kv.set("love", "low", 20);

        assertEquals("high", kv.get("love", 10)); // Exact
        assertEquals("high", kv.get("love", 15)); // Between
        assertEquals("low", kv.get("love", 20));  // Exact
        assertEquals("low", kv.get("love", 25));  // After
    }
}
