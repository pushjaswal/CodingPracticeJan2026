package org.example.serialization;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.example.openai.coding.serialization.KVSerializer;
import org.junit.jupiter.api.Test;

class KVSerializerTest {

    @Test
    void testBasic() {
        System.out.println("--- Test Basic ---");
        KVSerializer serializer = new KVSerializer();
        Map<String, String> original = Map.of("key1", "value1", "key2", "value2");

        String serialized = serializer.serialize(original);
        System.out.println("Input: " + original);
        System.out.println("Serialized: " + serialized);

        Map<String, String> deserialized = serializer.deserialize(serialized);
        System.out.println("Deserialized: " + deserialized);
        assertEquals(original, deserialized);
    }

    @Test
    void testSpecialChars() {
        System.out.println("\n--- Test Special Chars ---");
        KVSerializer serializer = new KVSerializer();
        Map<String, String> original = Map.of("a:b", "c\nd");

        String serialized = serializer.serialize(original);
        System.out.println("Input: " + original.toString().replace("\n", "\\n"));
        System.out.println("Serialized: " + serialized.replace("\n", "\\n"));

        Map<String, String> deserialized = serializer.deserialize(serialized);
        assertEquals(original, deserialized);
    }

    @Test
    void testEmptyStrings() {
        System.out.println("\n--- Test Empty Strings ---");
        KVSerializer serializer = new KVSerializer();
        Map<String, String> original = Map.of("", "");

        String serialized = serializer.serialize(original);
        System.out.println("Input: " + original);
        System.out.println("Serialized: " + serialized);

        Map<String, String> deserialized = serializer.deserialize(serialized);
        assertEquals(original, deserialized);
    }
}
