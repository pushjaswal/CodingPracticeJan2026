# In-Memory SQL Database: Study Guide 📚

## 1. High-Level Architecture
An In-Memory Database solves two competing problems:
1.  **Storage**: Storing data efficiently by Primary Key (Row ID).
2.  **Search**: Finding data efficiently by Value (WHERE clause).

To solve this, we use two parallel data structures:

### A. The Row Store (Storage)
*   **Structure**: `Map<Table, Map<RowID, RowData>>`
*   **Purpose**: O(1) lookup when you know the ID.
*   **Code**: `tables.get("users").get("u1")`

### B. The Inverted Index (Search)
*   **Structure**: `Map<Table, Map<Column, Map<Value, List<RowID>>>>`
*   **Purpose**: O(1) lookup when you know the Value.
*   **Code**: `index.get("users").get("age").get(30)` -> Returns `["u1", "u5"]`

### Visual Diagram
```mermaid
graph TD
    Client -->|Select where age=30| DB[Database]
    
    subgraph "1. Index Walk (Filtering)"
        DB --> I_Table[Map: Users]
        I_Table --> I_Col[Map: Age]
        I_Col --> I_Val[Map: 30]
        I_Val -->|Result| I_List["List: [u1, u5]"]
    end
    
    subgraph "2. Row Lookup (Fetching)"
        I_List -.->|Get u1| R_Store[Row Store: Users]
        R_Store -->|Return| Row_u1["{id: u1, name: Alice, age: 30}"]
    end
```

---

## 2. Critical Design Concepts

### A. Namespace Isolation 🛡️
*   **The Bug**: Using a global index `Map<Column, ...>`.
*   **The Problem**: If `Users` table has "name" and `Products` table has "name", searching for "Alice" might return a Product!
*   **The Fix**: Namespace everything by Table.
    *   `Map<TableName, Map<Column, ...>>`

### B. Immutability & Defensive Copies 🔒
*   **The Bug**: Returning the actual `HashMap` from the database.
*   **The Problem**: A user can do `db.select(...).put("hacked", true)`, corrupting the DB for everyone else.
*   **The Fix**: Return a **Copy** or an **Immutable** view.
    *   `new HashMap<>(internalRow)`

### C. The "Tearing" Problem (Atomicity) ⚡
*   **Scenario**: Thread A inserts a Row.
    1.  Adds to `Row Store`.
    2.  *(Thread A gets paused by OS)*.
    3.  Thread B searches the `Index`.
*   **Result**: Thread B sees the Row in the Store (maybe) but NOT in the Index. The state is inconsistent.
*   **Fix**: You need a Lock that covers **BOTH** operations.

---

## 3. Map-based vs. OOP-based (Interview Strategy)

| Feature | Map-Based (`Database.java`) | OOP-Based (`DatabaseII.java`) |
| :--- | :--- | :--- |
| **Speed** | Fast to write (15 mins) | Slower (25+ mins) |
| **Lookup** | O(1) (if using Maps) | O(1) |
| **Locking** | **Global Lock** (Bottleneck) | **Table Lock** (Scalable) |
| **Type Safety** | Low (Object everywhere) | High (Classes/Records) |
| **Recommendation** | Start here. | Pivot here for "Bonus Points". |

---

## 4. Concurrency Models

### Level 1: Global Locking (Simple)
One lock guards the entire universe.
*   **Pros**: Deadlock-free, easy to implement.
*   **Cons**: `Select` on "Users" blocks `Insert` on "Orders".
```mermaid
graph LR
    Thread1[Thread A: Insert Users] -->|Waiting| L{Global Lock 🔒}
    Thread2[Thread B: Read Orders] -->|Held by| L
```

### Level 2: Granular Table Locking (Scalable)
Each Table has its own `ReadWriteLock`.
*   **Pros**: massive concurrency. "Users" and "Orders" are independent.
*   **Cons**: Complex. Deadlocks possible if updating multiple tables (e.g. JOINs or Transactions).
```mermaid
graph TD
    Thread1[Thread A: Insert Users] -->|Acquires| L1{Users Lock 🔒}
    Thread2[Thread B: Read Orders] -->|Acquires| L2{Orders Lock 🔒}
    L1 -.->|Independent| L2
```

### Level 3: Row-Level Locking (God Mode) 🚀
Instead of locking the whole table, we lock only the specific **ID** being updated.
*   **Mechanism**: A `LockManager` (Map<ID, Lock>).
*   **Pros**: Extreme concurrency. Thread A updates "User-1", Thread B updates "User-2". No blocking!
*   **Cons**:
    *   **Deadlocks**: Update U1 then U2 vs Update U2 then U1.
    *   **Memory**: Millions of lock objects?
    *   **The Index Bottleneck**: Even if you lock rows separately, if both update the "Age" index, they clash on the Index Lock!

```java
// Logic for Row Level Locking
private final ConcurrentHashMap<String, ReentrantLock> rowLocks = new ConcurrentHashMap<>();

public void update(String id, ...) {
    ReentrantLock lock = rowLocks.computeIfAbsent(id, k -> new ReentrantLock());
    lock.lock();
    try {
        // Update ONLY this row
    } finally {
        lock.unlock();
    }
}
```

---

## 5. Staff-Level Checklist ✅
When asked to design a DB/Cache, verify:
1.  **Complexity**: Is Lookup O(1)? Is Delete O(1)?
2.  **Concurrency**: Did I protect internal state? Did I use the right granularity (Global vs. Granular)?
3.  **Isolation**: Did I mix up data from different tables/users?
4.  **Memory**: Am I leaking memory? (e.g., removing a Row but forgetting to remove it from the Index?)
