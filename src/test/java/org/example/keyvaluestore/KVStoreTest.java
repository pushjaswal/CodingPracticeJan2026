package org.example.keyvaluestore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.example.openai.coding.keyvaluestore.KVStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class KVStoreTest {

    private KVStore store;

    @BeforeEach
    void setUp() {
        store = new KVStore();
    }

    @Test
    void testBasicOperations() {
        store.set("key1", "value1");
        assertEquals("value1", store.get("key1"));

        store.delete("key1");
        assertNull(store.get("key1"));
    }

    @Test
    void testTransactionRollback() {
        store.set("key1", "initial");

        store.begin();
        store.set("key1", "updated");
        assertEquals("updated", store.get("key1"));
        store.rollback();

        assertEquals("initial", store.get("key1"));
    }

    @Test
    void testNestedTransactionCommit() {
        store.set("A", "original");

        store.begin(); // Parent
        store.set("B", "parentVal");

        store.begin(); // Child
        store.set("A", "childVal");
        store.set("B", "childVal");
        store.commit(); // Child commits -> Merges to Parent

        // Changes should be visible
        assertEquals("childVal", store.get("A"));
        assertEquals("childVal", store.get("B"));

        store.rollback(); // Parent rolls back -> Should undo EVERYTHING (Child + Parent)

        assertEquals("original", store.get("A"));
        assertNull(store.get("B"));
    }
}
