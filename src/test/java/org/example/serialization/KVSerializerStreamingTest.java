package org.example.serialization;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.example.openai.coding.serialization.KVSerializerStreaming;
import org.junit.jupiter.api.Test;

class KVSerializerStreamingTest {

    @Test
    void testBasic() throws IOException {
        KVSerializerStreaming serializer = new KVSerializerStreaming();
        Map<String, String> original = Map.of("key1", "value1", "key2", "value2");

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        serializer.serialize(original, baos);

        ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
        Map<String, String> deserialized = serializer.deserialize(bais);

        assertEquals(original, deserialized);
    }

    @Test
    void testSpecialChars() throws IOException {
        KVSerializerStreaming serializer = new KVSerializerStreaming();
        Map<String, String> original = Map.of("a:b", "c\nd");

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        serializer.serialize(original, baos);

        ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
        Map<String, String> deserialized = serializer.deserialize(bais);
        assertEquals(original, deserialized);
    }
}
