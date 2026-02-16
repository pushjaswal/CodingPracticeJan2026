package org.example.lsm;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.openai.coding.lsm.MemTable;
import org.junit.jupiter.api.Test;

class MemTableTest {

    @Test
    void testPutAndGet() {
        MemTable memTable = new MemTable(10);
        memTable.put("key1", "value1");
        assertEquals("value1", memTable.get("key1"));
    }

    @Test
    void testFlushAsync() throws InterruptedException {
        // Small capacity to trigger flush immediately
        MemTable memTable = new MemTable(2);

        memTable.put("k1", "v1");
        memTable.put("k2", "v2"); // Capacity reached (2)

        // This put should trigger flush of k1, k2 and start new table with k3
        memTable.put("k3", "v3");

        // Check memory state
        assertEquals("v3", memTable.get("k3"), "New key should be in mutable memory");
        assertNull(memTable.get("k1"), "Old key should be flushed (removed from mutable)");

        // Allow some time for Async Flush to file
        Thread.sleep(1000);

        // Verify File Creation
        File dir = new File(".");
        File[] sstFiles = dir.listFiles((d, name) -> name.startsWith("data-") && name.endsWith(".sst"));

        assertTrue(sstFiles != null && sstFiles.length > 0, "SSTable file should be created");

        // Cleanup
//        Arrays.stream(sstFiles).forEach(File::delete);
    }
}
