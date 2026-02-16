# Deep Dive: Nested Resumable Iterator

## 1. The Challenge
Iterate through a nested structure like `[1, [2, 3], 4]` as if it were flat: `1 -> 2 -> 3 -> 4`.
**Constraint:** Must be **Resumable**. We need to save the state as a string and restore it later.

---

## 2. The Solution: Depth First Search (DFS) with a Stack
We cannot use recursion (the call stack is not serializable). We must use an **Explicit Stack** of `Cursor` objects.

**Classes:**
*   `Cursor`: `{ List list, int index }`
*   `Stack`: Tracks "Where are we?" at each level.

### Visual Trace: `[1, [2, 3], 4]`

**Step 1: Initialization**
Stack has the Root List, pointing at index 0.
```mermaid
graph TD
    Stack --> C1[Cursor: Root List, Index: 0]
    C1 -->|Points to| Val1[1]
```

**Step 2: next() returns 1**
We return `1` and increment the index to `1`.
Now index `1` points to `[2, 3]`.
```mermaid
graph TD
    Stack --> C1[Cursor: Root List, Index: 1]
    C1 -->|Points to| List2([List: 2, 3])
```

**Step 3: hasNext() drills down**
`hasNext()` sees that `index 1` is a List.
1.  **Increment Parent Index**: Move Root Cursor to `2` (so we don't process this list again when we pop back).
2.  **Push Child**: Push a new Cursor for `[2, 3]` at index `0`.

```mermaid
graph TD
    Stack --> C2
    C2[Cursor: Child List, Index: 0] -->|Points to| Val2[2]
    Stack --> C1
    C1[Cursor: Root List, Index: 2] -->|Points to| Val4[4]
```
*> Notice: The parent cursor is "waiting" at index 2 (item 4) for the child to finish.*

---

## 3. Serialization (Save/Load)

Since the Lists themselves are immutable/constant, we only need to save the **Stack of Indices**.

**Current State (Inside the sublist):**
*   Root Cursor: Index 2
*   Child Cursor: Index 0
*   **Saved String**: `"2,0"`

### Restoration Logic (`load("2,0")`)
To restore, we follow the breadcrumbs.
1.  **Root List**: We definitely have this (passed to constructor).
2.  **Part 1 ("2")**: Set Root Cursor index to 2.
    *   *Implicit:* The sublist we are inside must be at index `2 - 1 = 1`.
    *   So, grab `root.get(1)` -> It's the Child List.
3.  **Part 2 ("0")**: Create new Cursor for Child List, set its index to 0.
    *   Push to Stack.

**Result:** The Stack is exactly reconstructed.

---

## 4. Why this matters for AI?
In training large models (like GPT):
1.  The "List" is a dataset of billions of files (sharded, nested structure).
2.  The "Training Job" is the Iterator.
3.  Process crashes after 3 days.
4.  **Resumability**: You reload the "Index String" and resume reading from byte 491,203 of File 1,024. You don't restart from File 1.
