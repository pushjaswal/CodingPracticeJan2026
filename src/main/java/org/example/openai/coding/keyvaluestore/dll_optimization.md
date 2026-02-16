# O(1) Commit with Doubly Linked List

To achieve **O(1) Commit**, we need to "merge" the child's transaction log into the parent's log without moving any data. We can do this by simply **removing the `BEGIN` node** from the linked list.

### Data Structures
1.  **`DLL` (Doubly Linked List)**: The main "Undo Log".
2.  **`Stack<Node>`**: Stores pointers to the `BEGIN` nodes, so we can find them instantly.

### The Algorithm

#### 1. State Before Commit
We have a Parent transaction and a Child transaction.
`Stack` points to `BEGIN_CHILD`.

```mermaid
graph LR
    subgraph Stack
        S[Stack Top] --> B2
    end

    subgraph Doubly Linked List
        Op1[Parent Op] <--> B2((BEGIN_CHILD))
        B2 <--> Op2[Child Op A]
        Op2 <--> Op3[Child Op B]
    end

    style B2 fill:#f96,stroke:#333,stroke-width:2px
```

#### 2. The Commit Operation (O(1))
We pop the Stack to get `BEGIN_CHILD`, then **unlink** it.
`Op1.next = Op2`
`Op2.prev = Op1`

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
**Result:** The "Child Ops" are now effectively part of the "Parent Ops" because the barrier is gone! We touched only 3 nodes. **O(1)**.

### Class Structure
You will need to implement a simple Node class:
```java
class Node {
    String key;
    String value;
    Node prev;
    Node next;
}
```
And maintain a `Node tail` for the end of the log.
