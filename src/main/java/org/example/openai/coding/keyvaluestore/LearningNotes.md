# OpenAI Interview Prep: In-Memory Key-Value Store

## 1. Problem Statement
Implement a transactional KV Store supporting `get`, `set`, `delete` with nested transactions (`begin`, `commit`, `rollback`).

---

## 2. Phase 1: Logic & Nested Transactions
The core challenge is handling **Nested Transactions**. A nested `commit` should not save to the database; it should **merge** changes into the parent transaction. A nested `rollback` should discard changes.

### The "Merge" Bug
If you simply discard the child's log on commit, the parent loses the ability to undo those changes.
```mermaid
sequenceDiagram
    participant Stack as Undo Stack
    participant Map as Data Map
    participant User

    Note over Stack, Map: Initial: Empty

    User->>Stack: begin() (Parent)
    Stack->>Stack: Push [BEGIN_1]

    User->>Stack: begin() (Child)
    Stack->>Stack: Push [BEGIN_2]

    User->>Map: set("B", 2)
    Map-->>Stack: Push Undo: (B=null)
    Note right of Stack: Stack: [BEGIN_1, BEGIN_2, (B=null)]

    User->>Stack: commit() (Child)
    Note right of Stack: ✅ CORRECT: Merges Logs
    Stack->>Stack: Remove ONLY BEGIN_2
    Note right of Stack: Stack: [BEGIN_1, (B=null)]
    Note right of Map: Map: {B=2}

    User->>Stack: rollback() (Parent)
    Stack->>Map: Replay Undo Log
    Note right of Stack: Pop (B=null) -> Remove B from Map
    Note right of Map: Map: {} (Correct!)
```

### Stack Evolution (Order Matters)
When merging logs, order must be preserved.
```mermaid
sequenceDiagram
    participant P as Parent Stack
    participant C as Child Ops (Temp)
    
    Note over P: [ ...Parent_Ops..., BEGIN_2, Undo_A, Undo_B ] <br/> (Top is Undo_B)

    Note over P: Step 1: Pop Child Ops to Temp
    P->>C: Pop Undo_B
    P->>C: Pop Undo_A
    Note over P: [ ...Parent_Ops..., BEGIN_2 ]
    Note over C: Temp is [Undo_B, Undo_A] <br/> (Top is Undo_A)

    Note over P: Step 2: Pop BEGIN (Commit)
    P->>P: Pop BEGIN_2
    Note over P: [ ...Parent_Ops... ]

    Note over P, C: Step 3: MERGE (Push Temp back to Parent)
    
    Note right of P: ⚠️ Order Check!
    Note right of P: We must push Undo_A, then Undo_B
    Note right of P: So that Undo_B is at the TOP (LIFO)
    
    C->>P: Pop Undo_A
    C->>P: Pop Undo_B
    
    Note over P: [ ...Parent_Ops..., Undo_A, Undo_B ] <br/> (Top is Undo_B)
    Note over P: ✅ Success! Parent now owns the undo history.
```

---

## 3. Phase 2: Optimization (O(1) Commit)
Merging stacks is **O(N)**. We can optimize this to **O(1)** using a Doubly Linked List (DLL). Instead of copying nodes, we just **unlink** the `BEGIN` node.

```mermaid
graph LR
    subgraph Stack
        S[Stack Top] --> B1[Parent BEGIN ...]
    end

    subgraph Doubly Linked List
        Op1[Parent Op] <--> Op2[Child Op A]
        Op2 <--> Op3[Child Op B]
    end
    
    B2((BEGIN_CHILD)) -.-> Unlinked[Garbage Collection]

    style Op1 fill:#9f9,stroke:#333
    style Op2 fill:#9f9,stroke:#333
```

---

## 4. Phase 3: Concurrency
If multiple threads use the store, they share the `Stack`. This causes race conditions.

### The Problem: Shared State
```mermaid
sequenceDiagram
    participant T1 as Thread 1
    participant T2 as Thread 2
    participant Stack as Shared Stack
    
    T1->>Stack: begin() (Pushes NODE_A)
    T2->>Stack: begin() (Pushes NODE_B)
    
    Note over Stack: Stack: [NODE_A, NODE_B]
    
    T1->>Stack: commit() (Expects to pop NODE_A)
    Stack-->>T1: Pops NODE_B (WRONG!)
    
    Note right of T1: 💥 T1 committed T2's transaction!
```

### The Solution: ThreadLocal Isolation
We use `ThreadLocal` to give each thread its own private Undo Log. The Data (`ConcurrentHashMap`) remains shared.

```mermaid
graph TD
    subgraph Shared Memory
        Map[ConcurrentHashMap (The Data)]
    end
    
    subgraph Thread 1
        S1[Stack 1]
        L1[Undo Log 1]
    end
    
    subgraph Thread 2
        S2[Stack 2]
        L2[Undo Log 2]
    end
    
    T1((Thread 1)) --> S1
    T1 --> L1
    T1 --> Map
    
    T2((Thread 2)) --> S2
    T2 --> L2
    T2 --> Map
```

---

## 5. Best Practices & Pitfalls

### The "Transaction Context" Pattern
Group your ThreadLocal state into a single object to handle initialization cleanly.
```java
private static class TransactionContext {
    final Stack<Node> stack = new Stack<>();
    final Node head = new Node();
    final Node tail = new Node();
    TransactionContext() { head.next = tail; tail.prev = head; }
}
private final ThreadLocal<TransactionContext> context = ThreadLocal.withInitial(TransactionContext::new);
```

### ⚠️ The Memory Leak Trap
ThreadLocals stick to threads. In web servers (thread pools), this causes memory leaks. Always clean up!
```java
try {
    store.begin();
    // work...
    store.commit();
} finally {
    store.clearContext(); // context.remove();
}
```
