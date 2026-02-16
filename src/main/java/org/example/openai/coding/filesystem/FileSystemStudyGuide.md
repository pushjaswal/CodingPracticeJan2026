# File System Study Guide 📂

## 1. Core Concepts
The File System problem is a hybrid of:
*   **Tree**: The hierarchical directory structure.
*   **Stack**: The path resolution logic (`cd ..`).

## 2. The Data Structure
Always define a simple `Dir` class. Maps are better than Lists for looking up children by name (O(1)).

```java
class Dir {
    String name;
    Map<String, Dir> subDirs = new HashMap<>();
    Dir parent; // Critical for "cd .."
}
```

## 3. The "Gotchas" 🛑

### A. The "Split" Trap
`String.split("/")` behaves weirdly:
*   `/a/b` -> `["", "a", "b"]` (First element is empty!)
*   `a/b` -> `["a", "b"]`
**Fix**: ALWAYS check `if (dir.isEmpty()) continue;`.

### B. The `mkdir` Paradox
Do NOT call `cd(path)` inside `mkdir(path)`.
*   `mkdir` needs to create the folder.
*   `cd` expects it to exist.
*   Calling `cd` inside `mkdir` creates a circular dependency or crashes.

### C. String Reversal vs. Stack
When building `currentPath()`:
*   **Wrong**: `StringBuilder.reverse()` -> Reverses characters! (`/home` -> `emoh/`)
*   **Inefficient**: `sb.insert(0, ...)` -> O(N²) quadratic copying.
*   **Correct**: Push names to a **Stack**, then `String.join("/", stack)`. O(N).

## 4. Modern Java Tips
*   **`Deque<String> stack = new ArrayDeque<>()`**: Prefer `ArrayDeque` over `Stack` (Vector-based) or `LinkedList`.
*   **`String.join("/", collection)`**: Cleanest way to assemble paths.

## 5. Staff-Level Complexity
*   **Symbolic Links**: If asked, treating a SymLink as a special Node type that points to another Dir node creates a **Graph** (Cycles possible!). You'd need a `visited` set to prevent infinite loops.
