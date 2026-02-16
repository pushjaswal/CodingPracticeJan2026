# Concurrency in KV Store (DLL Edition)

## The Core Challenge: Isolation
Since we chose the **Undo Log** pattern (writing directly to the map), we have a concurrency trade-off:
- **Dirty Reads**: Because `set()` updates the real map immediately, Thread B will see Thread A's changes *before* Thread A commits.
- **Race Conditions**: If we share the `head` and `tail` pointers, threads will corrupt the Linked List.

## The Design: Thread-Local transaction History

To make our `KVStore` thread-safe, we keep the **Data** shared but the **Transaction History** private.

### 1. Shared Data
```java
// Must be concurrent to handle simultaneous reads/writes
private final Map<String, String> dataStoreMap = new ConcurrentHashMap<>();
```

### 2. Thread-Local DLL
Each thread needs its *own* undo log. We cannot share the Linked List because Thread A popping Thread B's node would be disastrous.

```java
// Each thread has its own "Stack of Stacks" (References to its own loops)
private final ThreadLocal<Stack<Node>> transactionStack = ThreadLocal.withInitial(Stack::new);

// Each thread has its own Head/Tail for its private linked list
private final ThreadLocal<Node> head = ThreadLocal.withInitial(Node::new);
private final ThreadLocal<Node> tail = ThreadLocal.withInitial(Node::new);
```

### 3. Initialization Logic
Since `ThreadLocal.withInitial` just creates the object, we need to ensure they are linked (`head <-> tail`) before use.
```java
private void ensureInit() {
    if (head.get().next == null) {
        head.get().next = tail.get();
        tail.get().prev = head.get();
    }
}
```

## Architecture Diagram

```mermaid
graph TD
    subgraph Shared Memory
        Map[ConcurrentHashMap]
    end
    
    subgraph Thread 1 context
        H1[Head] <--> N1[Node A] <--> N2[Node B] <--> T1[Tail]
        S1[Stack: Ptr to N1, N2]
    end
    
    subgraph Thread 2 context
        H2[Head] <--> N3[Node C] <--> T2[Tail]
        S2[Stack: Ptr to N3]
    end
    
    Thread1 --> H1
    Thread1 --> S1
    Thread1 --> Map
    
    Thread2 --> H2
    Thread2 --> S2
    Thread2 --> Map
```

## Trade-off Analysis (Staff Level)
| Feature | Undo Log (Current) | Write Buffer (Alternative) |
| :--- | :--- | :--- |
| **Writes** | Fast (O(1)) | Slow (Copy on Commit) |
| **Reads** | **Dirty Reads** (See uncommitted data) | **Snapshot Isolation** (Clean reads) |
| **Complexity** | High (Row locks needed for strict isolation) | Medium (Merge logic needed) |

**Conclusion:** This design prevents crashes (Thread Safety) but allows Dirty Reads. For a coding interview, this distinction is crucial to mention.
