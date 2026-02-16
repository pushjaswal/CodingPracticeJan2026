# OpenAI Staff/Principal Engineering Prep: The Master Guide 🧠

> **Philosophy**: OpenAI interviews focus on *practical, evolvable systems* rather than puzzle algorithms. Code must be clean, thread-safe, and cleanly separated.

---

## Module 1: Core Coding (The "Tactical" Layer)

### 1. Key-Value Store (Transaction Logic)
*   **Problem**: Nested Transactions (`BEGIN`, `COMMIT`, `ROLLBACK`).
*   **Key Insight**: Use a **Stack** of Maps.
    *   Read: Look from Top (Newest) to Bottom (Base).
    *   Write: Always write to Top.
*   **Concurrency**: `ThreadLocal<Stack<Map>>` isolates transactions per user/thread.

### 2. LRU Cache (The Classic)
*   **Structure**: `HashMap<Key, Node>` + `DoublyLinkedList`.
*   **Key Insight**: `get(k)` is a **WRITE** operation (moves node to front). Needs exclusive lock.
*   **Thread Safety**: Use `ReentrantLock`. `ReadWriteLock` fails here because readers mutate the list order.

### 3. File System (Tree + Path Logic)
*   **Structure**: Tree of `Dir` nodes.
*   **Key Insight**: Handling `..` requires `Stack` logic or `Parent` pointers.
*   **Trap**: `path.split("/")` returns empty strings. Handle `if (token.isEmpty()) continue;`.
*   **Optimization**: Building `currentPath`? Use a **Stack** to collect names, then join. Prepending strings is O(N²).

---

## Module 2: System Components (The "Component" Layer)

### 4. Rate Limiter (Token Bucket)
*   **Algorithm**: `tokens = min(capacity, old_tokens + (now - last_refill) * rate)`.
*   **Thread Safety**: `AtomicInteger` is NOT enough for multi-step updates. Use `synchronized` or `ReentrantLock`.
*   **Distributed**: Redis + Lua Script (Atomic Execution). "Check and Set" in one round trip.

### 5. Distributed ID Generator (Snowflake)
*   **Bit Layout**: `[Sign(1)][Timestamp(41)][MachineID(10)][Sequence(12)]`.
*   **Key Insight**: Bitwise OR (`|`) to combine, Left Shift (`<<`) to position.
*   **Clock Skew**: If `now < lastTimestamp`, wait or throw. **Never** move backwards.

### 6. Dependency Injection Container (Graph)
*   **Problem**: Instantiate `A` -> needs `B` -> needs `C`.
*   **Algorithm**: DFS on the dependency graph.
*   **Cycle Detection**: `visited` vs `instantiating` sets. If you see a node in `instantiating`, it's a cycle (`A->B->A`).

---

## Module 3: Storage Engines (The "Deep" Layer)

### 7. LSM Tree (Log-Structured Merge)
*   **Write**: Append to WAL -> Insert to `MemTable` (Red-Black Tree, Sorted).
*   **Read**: Check MemTable -> Check SSTables on Disk (Newest to Oldest).
*   **Compaction**: Merge Sort. Combine small sorted files into large sorted files.
*   **Bloom Filter**: Optimization to quickly say "Key definitely doesn't exist".

### 8. In-Memory SQL Database
*   **Locking**:
    *   **Global Lock**: Simple, but serializes everything. Bad.
    *   **Table Lock**: Balanced. Allows concurrent access to different tables.
    *   **Row Lock**: High overhead, complex deadlock risk. Overkill for simple interviews.
*   **Indexing**: `Map<Column, Map<Value, List<RowID>>>`. Inverted Index.

### 9. KV Serialization
*   **Problem**: Transmit data that contains delimiters (`:` or `\n`).
*   **Anti-Pattern**: Splitting by delimiter. `split(":")` breaks on `"Time: 12:00"`.
*   **Solution**: **Length-Prefixing** (TLV). `len:content`.
*   **Algorithm**:
    *   Serialize: `sb.append(len).append(':').append(str)`
    *   Deserialize: Read digits -> Parse Int -> Read substring.

    *   Deserialize: Read digits -> Parse Int -> Read substring.

### 10. File System: Storage Focus (LeetCode 588)
*   **Difference**: Focus is on **Content** and **Strict Paths** (not navigation `..`).
*   **Data Structure**: **Trie** (Prefix Tree).
*   **Sorting**: Use `TreeMap<String, Node>` for children to get lexicographic `ls` for free.
*   **Helpers**: `navigatePath(path)` returns the Node. Use it for `mkdir`, `read`, `write`.

### 11. Text Editor (Undo/Redo) ✍️
*   **Core**: Managing a cursor and a stream of text.
*   **Data Structure**:
    *   **Two Stacks**: `leftStack` (chars before cursor) and `rightStack` (chars after). O(1) insert/delete.
    *   **Gap Buffer**: Array with a "gap" (for systems).
*   **Undo/Redo**: **Command Pattern**. Store `Action` objects (e.g., `INSERT(c)`, `DELETE(c)`) in a stack.

### 12. Nested Iterator 📦
*   **Goal**: Flatten a list of lists (e.g., `[[1,2], 3, [4, [5]]]`).
*   **Approach**:
    *   **Recursive**: Eagerly flat to List. Easy.
    *   **Recursive**: Eagerly flat to List. Easy.
    *   **Stack**: Lazy evaluation. Push Iterators to stack. Only find `next` when asked. (Staff Level).

### 13. Practical Utilities (Karat Style) 🛠️
*   **Goal**: Write a working mini-app in 45 mins. Clean code is #1.
*   **Examples**:
    *   **In-Memory DB**: `select(columns) where x = y`. (Filter logic).
    *   **Dependency Resolver**: Find earliest version supporting a feature. (Graph/Tree).
    *   **Badge Access System**: List users who entered but didn't exit. (HashMap + Set).

---

## Checklists for Every Question 📝

### 1. The "Clean Code" Check
*   [ ] **Helper Methods**: `removeNode`, `addToFront`, `isCycle`. Don't write 50-line functions.
*   [ ] **Sentinels**: Dummy Head/Tail for Linked Lists. Removes `null` checks.
*   [ ] **Constants**: `MAX_CAPACITY`, `DEFAULT_TIMEOUT`. No magic numbers.

### 2. The "Concurrency" Check
*   [ ] **Shared State**: Is this Map shared? If yes, Lock it.
*   [ ] **Compound Actions**: `if (!map.containsKey) map.put` is NOT atomic. Needs `putIfAbsent` or a Lock block.
*   [ ] **Deadlocks**: Do you acquire multiple locks? Order matters.

### 3. The "Expansion" Check (Follow-ups)
*   [ ] "What if it crashes?" -> WAL (Write Ahead Log).
*   [ ] "What if it's too big?" -> Sharding (Consistent Hashing).
*   [ ] "What if it's slow?" -> Caching, Indexes, Bloom Filters.
