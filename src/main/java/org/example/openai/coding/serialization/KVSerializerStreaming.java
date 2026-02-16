package org.example.openai.coding.serialization;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Advanced Implementation: Streaming / Zero-Copy. Uses InputStream/OutputStream
 * to avoid creating large intermediate Strings. This is "Staff Level" for
 * memory efficiency but complex to implement.
 */
public class KVSerializerStreaming {

    public void serialize(Map<String, String> data, OutputStream out) throws IOException {
        if (data == null || data.isEmpty()) {
            return;
        }

        for (Map.Entry<String, String> entry : data.entrySet()) {
            String key = entry.getKey();
            out.write(String.valueOf(key.length()).getBytes());
            out.write(':');
            out.write(key.getBytes());

            String value = entry.getValue();
            out.write(String.valueOf(value.length()).getBytes());
            out.write(':');
            out.write(value.getBytes());
        }
    }

    public Map<String, String> deserialize(InputStream in) throws IOException {
        Map<String, String> map = new HashMap<>();

        while (true) {
            String key = readToken(in);
            if (key == null) {
                break; // End of Stream
            }
            String value = readToken(in);
            if (value == null) {
                throw new IOException("Found Key but no Value!");
            }

            map.put(key, value);
        }
        return map;
    }

    private String readToken(InputStream in) throws IOException {
        StringBuilder lenSb = new StringBuilder();
        int b;
        while ((b = in.read()) != -1 && b != ':') {
            if (!Character.isDigit(b)) {
                throw new IOException("Malformed format: Expected digit, got " + (char) b);
            }
            lenSb.append((char) b);
        }

        if (b == -1 && lenSb.isEmpty()) {
            return null;
        }
        if (b == -1) {
            throw new IOException("Unexpected EOF while reading length");
        }

        int len = Integer.parseInt(lenSb.toString());

        byte[] buffer = new byte[len];
        int totalRead = 0;
        while (totalRead < len) {
            int bytesRead = in.read(buffer, totalRead, len - totalRead);
            if (bytesRead == -1) {
                break;
            }
            totalRead += bytesRead;
        }

        if (totalRead < len) {
            throw new IOException("Unexpected EOF while reading content");
        }

        return new String(buffer);
    }
}
