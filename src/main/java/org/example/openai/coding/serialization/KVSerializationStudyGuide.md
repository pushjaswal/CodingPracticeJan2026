# KV Serialization Study Guide 🧶

## 1. The Core Problem
**"How do you transmit data when the data itself contains your delimiters?"**
*   If you use `,` or `:`, the data might contain it (`"New York, NY"`).
*   If you escape it (`\,`), you then have to escape the escape char (`\\`). It gets messy.

## 2. The Solution: Length-Prefixing (TLV)
**Type-Length-Value** is the industry standard (used in Protobuf, Kafka, etc.).
For this interview, we just use **Length-Value** strings.
*   Format: `[Length]:[Content]`
*   Example: `key="a:b"`, `val="c"`
*   Serialized: `3:a:b1:c`

### Why it's Staff Level:
1.  **Binary Safe**: Works for Strings, Images, Bytes.
2.  **No Escaping**: You never scan the content for special chars. You just skip `Length` bytes.
3.  **Simple Parsing**: `substring(start, start + len)`.

## 3. The "Gotchas" 🛑
*   **Off-by-One**: `substring(index, index + len)` vs `substring(index + 1, index + 1 + len)`.
    *   *Fix*: Explicitly track the cursor position. `cursor += len`.
*   **Parsing the Length**: You must read digits until you find the delimiter (`:`). You can't assume length is 1 digit! (`1056:content...`).

## 4. Raising The Bar 🏋️‍♀️

### A. Streaming (Memory Efficiency)
*   **Problem**: `StringBuilder` requires O(N) memory. If the map is 10GB, you crash.
*   **Solution**: `serialize(Map map, OutputStream out)`.
    *   Write bytes directly to the socket/file.
    *   `out.write(len); out.write(':'); out.write(bytes);`

### B. Type Safety (Generics?)
*   If you want to support `Map<String, Integer>`, you need a **Type Tag**.
*   Format: `[Type][Length]:[Content]`
*   Example: `i3:123` (Integer, len 3, val 123). `s3:abc` (String, len 3, val abc).

### C. Validation
*   What if the string ends abruptly? (`5:abc`).
*   Your `deserialize` loop must check `if (right + num > data.length()) throw exception`.
