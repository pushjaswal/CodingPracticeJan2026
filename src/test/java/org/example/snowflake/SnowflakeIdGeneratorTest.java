package org.example.snowflake;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.openai.coding.snowflake.SnowflakeIdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SnowflakeIdGeneratorTest {

    private SnowflakeIdGenerator generator;

    @BeforeEach
    void setUp() {
        // Datacenter 1, Machine 1
        generator = new SnowflakeIdGenerator(1, 1);
    }

    @Test
    void testUniqueness() {
        Set<Long> ids = new HashSet<>();
        int count = 1000;

        for (int i = 0; i < count; i++) {
            ids.add(generator.nextId());
        }

        assertEquals(count, ids.size(), "All generated IDs must be unique");
        System.out.println(ids);
    }

    @Test
    void testMonotonicIncreasing() {
        long lastId = 0;
        for (int i = 0; i < 1000; i++) {
            long currentId = generator.nextId();
            assertTrue(currentId > lastId, "IDs must strictly increase in value");
            lastId = currentId;
        }
    }

    @Test
    void testBitStructure() {
        // Create a generator with specific Machine/DC
        SnowflakeIdGenerator specificGen = new SnowflakeIdGenerator(5, 10);
        long id = specificGen.nextId();

        // Extract Datacenter (Shift right 17, Mask 5 bits)
        long dcId = (id >> 17) & 0x1F; // 0x1F is 11111 (31)

        // Extract Machine (Shift right 12, Mask 5 bits)
        long machineId = (id >> 12) & 0x1F;

        assertEquals(5, dcId, "Datacenter ID bit extraction failed");
        assertEquals(10, machineId, "Machine ID bit extraction failed");
    }
}
