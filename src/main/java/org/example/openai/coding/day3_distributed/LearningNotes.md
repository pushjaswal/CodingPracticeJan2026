# Day 3: Distributed Aggregation (Converge Cast) 📡

> **The "Snowflake" Question:**
> "In a distributed system where nodes only know their neighbors, how do you count the total number of nodes?"
>
> This is a **Converge Cast** problem. It's essentially a **Post-Order Tree Traversal** implemented with async messages.

---

## 1. The Async Problem
In a normal recursive tree traversal, you do this:
```java
int count(Node node) {
    int sum = 1;
    for (Node child : node.children) {
        sum += count(child); // BLOCKING CALL!
    }
    return sum;
}
```
In a distributed system, **you cannot block**. A network call takes 50ms to 5000ms. If you block a thread, your system collapses.

## 2. The Event-Driven Solution
Instead of returning a value, we **send messages**.

### Phase 1: Broadcast (Downstream)
The Root sends a `INIT` message to all children. Children forward it down until it hits the leaves.
*   This establishes the "Parent-Child" relationship if it doesn't already exist (Spanning Tree construction).

### Phase 2: Converge (Upstream)
Leaves send `RESULT(1)` to their parent.
**Parents MUST Wait.**
*   A parent cannot reply to *its* parent until it has heard from **ALL** of its children.
*   **State:** The parent maintains a `Set<int> expected_children` and a `current_sum`.
*   **Trigger:** On every `RESULT` message:
    1.  Add payload to `current_sum`.
    2.  Remove child from `expected_children`.
    3.  **If `expected_children` is empty:** Send `RESULT(current_sum + 1)` to parent.

---

## 3. The Skeleton: Simulated Actor System

We will simulate this in a single process using a `Queue` to act as the "Network".
*   `Node` class: Has `id`, `parentId`, `children`.
*   `sendMessage(to, msg)`: Pushes to the global queue.
*   `onMessage(msg)`: The event handler key to the solution.
