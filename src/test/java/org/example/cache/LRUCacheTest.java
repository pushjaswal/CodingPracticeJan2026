package org.example.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.example.openai.coding.cache.LRUCache;
import org.junit.jupiter.api.Test;

class LRUCacheTest {

    @Test
    void testBasicPutAndGet() {
        LRUCache<Integer, Integer> cache = new LRUCache<>(2);
        cache.put(1, 10);
        assertEquals(10, cache.get(1));
    }

    @Test
    void testUpdateValue() {
        LRUCache<Integer, Integer> cache = new LRUCache<>(2);
        cache.put(1, 10);
        cache.put(1, 20); // Update
        assertEquals(20, cache.get(1));
    }

    @Test
    void testEviction() {
        LRUCache<Integer, Integer> cache = new LRUCache<>(2);
        cache.put(1, 10);
        cache.put(2, 20);
        cache.put(3, 30); // Should evict 1 (if 1 was least recently used)

        // Verify 3 exists
        assertEquals(30, cache.get(3));

        // Verify 1 is gone
        assertNull(cache.get(1));
    }

    @Test
    void testLRUOrdering() {
        LRUCache<Integer, Integer> cache = new LRUCache<>(2);
        cache.put(1, 10);
        cache.put(2, 20);

        // Access 1, making it MRU. 2 becomes LRU.
        cache.get(1);

        cache.put(3, 30); // Should evict 2 (LRU), keep 1 (MRU)

        assertEquals(10, cache.get(1));
        assertNull(cache.get(2));
    }
}
