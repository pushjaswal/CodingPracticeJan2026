# In-Memory Database: Design Review

## 1. Thread Safety Analysis (Why "Thread Safety Aside"?)
The current `HashMap` implementation is **not thread-safe** for multi-threaded environments (like a web server).

### A. The Race Condition (Corrupt Internal State)
`HashMap` does not handle concurrent writes. If two threads `put()` simultaneously, the internal linked list/tree of the map can become cyclic or lose data, causing infinite loops or crashes.

### B. Atomicity (The "Tearing" Problem)
Your `insert`/`update` operations touch two distinct data structures:
1.  `tables` (Actual Data)
2.  `index` (Search Index)

**Scenario:**
1.  Thread A adds "John" to `tables`.
2.  *Context Switch*
3.  Thread B searches for "John" in `index`.
4.  Thread B sees "John" in `tables` (maybe) but NOT in `index`. **Inconsistent State.**

### C. The Solution: Read/Write Locks
We need transaction boundaries.
*   **Inserts/Updates**: Need an **Exclusive Lock** (`WriteLock`). No one else can read or write.
*   **Selects**: Need a **Shared Lock** (`ReadLock`). Multiple people can read at once, but no one can write.

## 2. Structural Critique: Maps vs. Classes

### Option A: Nested Maps (Current)
`Map<TableName, Map<RowID, Map<Col, Val>>>`
*   **Pros**: extremely fast to write in an interview (5 mins). Very flexible (schemaless).
*   **Cons**:
    *   **Global Locking**: To make this safe, you'd likely lock the *entire* `tables` map. One user updating "Users" blocks another user searching "Products". (Low Throughput).
    *   **Type Safety**: You can put an `Integer` age in row 1 and a `String` age in row 2. Chaos.

### Option B: Object-Oriented (Table / Row / Column)
Creating valid classes is the "Senior Engineer" approach.

```java
class Table {
    String name;
    Map<String, Row> rows = new HashMap<>();
    Map<String, Index> indices = new HashMap<>();
    
    // CRITICAL: Each table has its OWN lock!
    ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public void insert(Row row) {
        lock.writeLock().lock();
        try {
            // update rows
            // update indices
        } finally {
            lock.writeLock().unlock();
        }
    }
}
```

*   **Pros**:
    *   **Granular Locking**: Updating "Users" only locks the "Users" table. "Products" is free. **High Concurrency.**
    *   **Encapsulation**: The logic for maintaining the index lives *inside* the Table, not in the global Database class.
*   **Cons**: Takes 20+ minutes to structure correctly.

## 3. Verdict for Interviews
1.  **Start with Maps** (Speed).
2.  **Explicitly Mention**: "I'm using nested Maps for speed, but ideally I'd implement a `Table` class to allow per-table locking and schema validation."
3.  This shows you know the trade-off without wasting time typing getters/setters.
