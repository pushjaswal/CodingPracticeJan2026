# Zero Copy & Streaming: The "Why" 🧠

## 1. The Problem: "Standard" Serialization
When you do `String s = sb.toString()`, you abuse the Memory Hierarchy.

**Flow of Data:**
1.  **Heap (Map)**: `Key` exists as an Object.
2.  **Heap (SB)**: `sb.append(key)` -> Copies chars to a new array.
3.  **Heap (String)**: `sb.toString()` -> Copies chars again to immutable String.
4.  **Heap (Bytes)**: `str.getBytes()` -> Copies chars to byte[].
5.  **Kernel Buffer**: `socket.write(bytes)` -> Copies bytes to OS.
6.  **Network Card**: DMA -> Sends to network.

**Cost:**
*   4x Memory Usage.
*   GC Pressure (Huge Strings die young).
*   If Map is 1GB, you need 4GB+ RAM just to send it.

## 2. The Solution: Streaming (Zero Intermediate Buffers)
If you write directly to `OutputStream`, you skip steps 2, 3, and 4.

**Flow:**
1.  **Heap (Map)**: `Key` exists.
2.  **OS Buffer**: `out.write(key.getBytes())`.
    *   No StringBuilder.
    *   No massive String.
    *   **Memory Usage**: Constant (O(1)). You process one key at a time.

## 3. "True" Zero Copy (DMA) ⚡️
*   **What**: Transfer data from Disk directly to Network Card without CPU touching it.
*   **Command**: `FileChannel.transferTo()` / `sendfile`.
*   **Use Case**: Kafka, NGINX (Static files).
*   **Not Applicable Here**: Because `Map` is in Heap (RAM), CPU *must* read it. So "Streaming" is the best we can do for Java Objects.

## 4. Implementation Goal
Don't use `StringBuilder`.
```java
public void serialize(Map<String, String> data, OutputStream out) throws IOException {
    for (var entry : data.entrySet()) {
        // Write Length
        out.write(String.valueOf(entry.getKey().length()).getBytes());
        out.write(':');
        // Write Content
        out.write(entry.getKey().getBytes());
        // Same for Value...
    }
}
```
