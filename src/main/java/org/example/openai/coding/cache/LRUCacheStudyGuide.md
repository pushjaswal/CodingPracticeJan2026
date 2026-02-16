# LRU Cache: Study Guide & Code Scrutiny 🧠

## 1. Code Scrutiny: `LRUCache.java`
**Functionality**: ✅ Correct. Passing all tests.
**Complexity**: ✅ O(1) for `get` and `put`.

### Critique 1: Redundant Branching in `put`
Your `put` logic has duplicate code:
```java
if (node != null) {
    map.put(key, node);     // <--- Duplicate
    addToFront(node);       // <--- Duplicate
} else {
    Node newNode = ...
    map.put(key, newNode);  // <--- Duplicate
    addToFront(newNode);    // <--- Duplicate
}
```
**Optimized Version**:
```java
public void put(int key, int value) {
    if (map.containsKey(key)) {
        Node node = map.get(key);
        removeNode(node);     // Unlink old spot
        node.value = value;   // Update data
        addToFront(node);     // Move to front
        return;               // Done!
    }

    if (map.size() >= capacity) {
        // Evict LRU
        Node lru = tail.prev;
        removeNode(lru);
        map.remove(lru.key);
    }
    
    // Create New
    Node newNode = new Node(key, value);
    map.put(key, newNode);
    addToFront(newNode);
}
```

---

## 2. Concept: The "HashMap + DLL" Pattern
This is a ubiquitous pattern in Systems Design.
*   **HashMap**: Gives O(1) random access (finding the user).
*   **DLL**: Gives O(1) sequential access (moving user to front).

```mermaid
graph TD
    Map[HashMap] -->|key: 1| Node1
    Map -->|key: 2| Node2
    
    subgraph "Doubly Linked List (Order)"
        Head <--> Node2[Node 2 (MRU)]
        Node2 <--> Node1[Node 1]
        Node1 <--> Tail[Tail (LRU)]
    end
```

---

## 3. Modern Java Best Practices (Preventative Measures) 🛡️

You asked what "modern" annotations or styles to use.

### A. `@Nonnull` / `@Nullable`
*   **What**: Documentation that tools (IntelliJ, SpotBugs) can enforce.
*   **Where**: On method arguments and return types.
*   **Why**: Prevents NPE (NullPointerException) at compile time (or edit time).
```java
public void put(@Nonnull String key, @Nullable String value) { ... }
```
*   *Note*: Usually requires a dependency like `compileOnly 'com.google.code.findbugs:jsr305:3.0.2'`.

### B. `Optional<T>`
*   **When to use**: Return types where "Not Found" is a valid result.
*   **When NOT to use**: 
    1.  **Arguments**: `void do(Optional<String> s)` -> Bad! Just overload the method or use `@Nullable`.
    2.  **Fields**: `class User { Optional<String> name; }` -> Bad! Uses extra memory wrappers.
*   **Example in LRU**:
    ```java
    public Optional<Integer> get(int key) {
        if (!map.containsKey(key)) return Optional.empty();
        // ...
        return Optional.of(node.value);
    }
    ```
    *Better than throwing Exception or returning -1!*

### C. `final` Keyword (Immutable by Default)
*   **Variable**: `final int capacity` -> Good (Intent).
*   **Arguments**: `put(final int key, final int val)` -> Good (Safety).
*   *Verdict*: Use it for fields. Use it for args/locals if your team enforces it, but some find it noisy.

### D. Records (Java 14+)
*   Great for Data Carriers (`Node` could technically be a class, but external DTOs should be Records).
*   You used this in `DatabaseII`. Keep doing it!

---

## 4. Final Checklist for Interviews
1.  **Dummy Nodes**: ALWAYS use Head/Tail sentinels. Saves 5 minutes of debugging null checks.
2.  **Helper Methods**: ALWAYS write `removeNode` and `addToFront`. Don't inline logic.
3.  **Map.remove()**: Don't forget to remove from the **Map** when you evict from the **List**! (Common bug).
