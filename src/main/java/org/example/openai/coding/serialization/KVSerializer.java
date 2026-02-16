package org.example.openai.coding.serialization;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class KVSerializer {

    /**
     * Serializes a Map into a String. Handles keys/values containing
     * delimiters, newlines, etc.
     */
    public String serialize(Map<String, String> data) {
        StringBuilder sb = new StringBuilder();
        for(Map.Entry<String, String> entry: data.entrySet()) {
            sb.append(entry.getKey().length()).append(":").append(entry.getKey());
            sb.append(entry.getValue().length()).append(":").append(entry.getValue());
        }
        return sb.toString();
    }

    /**
     * Deserializes a String back into a Map.
     */
    public Map<String, String> deserialize(String data) {
        if (data == null || data.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String, String> map = new HashMap<>();

        int i = 0;
        int n = data.length();

        while (i < n) {

            int keyLength = 0;
            while (i < n && Character.isDigit(data.charAt(i))) {
                keyLength = keyLength * 10 + (data.charAt(i) - '0');
                i++;
            }
            i++;
            String key = data.substring(i, i + keyLength);
            i += keyLength;

            int valueLength = 0;
            while (i < n && Character.isDigit(data.charAt(i))) {
                valueLength = valueLength * 10 + (data.charAt(i) - '0');
                i++;
            }
            i++;
            String value = data.substring(i, i + valueLength);
            i += valueLength;

            map.put(key, value);
        }

        return map;
    }

    public static void main(String[] args) {
        KVSerializer kvSerializer = new KVSerializer();
        System.out.println(kvSerializer.serialize(Map.of("Hello","What's", "Your", "Name?")));
        System.out.println(kvSerializer.deserialize("5:Hello6:What's4:Your5:Name?"));
    }
}
