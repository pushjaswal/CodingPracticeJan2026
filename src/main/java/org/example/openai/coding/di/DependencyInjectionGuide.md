# Dependency Injection Container: The Complete Study Guide

## 1. High-Level Concept: The "Inversion of Control"
Normally, objects create their own dependencies. In DI, a third party (the Container) creates and "injects" them.
*   **Old Way**: `class A { B b = new B(); }` (Tight Coupling)
*   **DI Way**: `class A { B b; public A(B b) { this.b = b; } }` (Loose Coupling)

## 2. The Core Algorithm: Graph Resolution (DFS)
Dependencies form a **Directed Graph**.
*   **Nodes**: Classes (`ServiceA`, `ServiceB`, `ServiceC`)
*   **Edges**: Constructor arguments (`A` depends on `B`).

When you ask for `ServiceA`, the Container performs a **Depth First Search (DFS)** traversal to build the tree from the leaves up.

### Diagram: DFS Recursion
```mermaid
graph TD
    User((User)) -->|1. getBean A| Container
    Container -->|2. createInstance A| A[ServiceA]
    A -.->|3. needs| B[ServiceB]
    Container -->|4. createInstance B| B
    B -.->|5. needs| C[ServiceC]
    Container -->|6. createInstance C| C
    C -.->|7. needs| None[No Dependencies]
    Container -->|8. return C| B
    Container -->|9. return B| A
    Container -->|10. return A| User
```

## 3. Java Reflection: The "Magic" Explained
Reflection allows Java code to inspect itself at runtime.

### API Cheatsheet
| Method | Description |
| :--- | :--- |
| `clazz.getConstructors()` | Returns array of **PUBLIC** constructors. |
| `constructor.getParameterTypes()` | Returns the classes required by the constructor (e.g. `[ServiceB.class, ServiceC.class]`). |
| `constructor.newInstance(args)` | The magic line. Equivalent to `new MyClass(args[0], args[1])`. |

### Visualizing Reflection Flow
```mermaid
sequenceDiagram
    participant Container
    participant Class as Class ServiceA
    participant Ctor as Constructor
    
    Container->>Class: getConstructors()
    Class-->>Container: [Constructor(ServiceB)]
    
    Container->>Ctor: getParameterTypes()
    Ctor-->>Container: [ServiceB.class]
    
    Note over Container: Recursively resolve ServiceB...
    
    Container->>Ctor: newInstance(serviceB_instance)
    Ctor-->>Container: Returns new ServiceA(serviceB)
```

## 4. Coding Patterns & "Staff Level" Depth

### A. Generics: `<T> T`
```java
// Logic: "I declare a type T, and I promise to return exactly that type."
private <T> T createInstance(Class<T> clazz) { ... }
```
*   **Why?** It provides **Type Safety** to the caller.
*   `Container.getBean(String.class)` -> Returns `String` (no cast needed by user).
*   `Container.getBean(ServiceA.class)` -> Returns `ServiceA`.

### B. Circular Dependency Detection
**Problem:** `A` needs `B`, `B` needs `A`.
**Result:** Infinite Recursion (`StackOverflowError`).
**Solution:** Recursion Stack Tracking.

We maintain a `Set<Class<?>> currentlyCreating`.
1.  **Push**: Before creating `A`, add `A` to Set.
2.  **Check**: If `A` is *already* in Set, **STOP!** Cycle detected.
3.  **Pop**: After `A` is finished, remove `A` from Set.

```mermaid
graph TD
    Start --> CreateA[Create A]
    CreateA --> AddSet{Add A to Set}
    AddSet -->|Success| CreateB[Create B]
    CreateB --> AddSetB{Add B to Set}
    AddSetB -->|Success| CreateA_Again[Create A]
    CreateA_Again --> CheckSet{Check Set}
    CheckSet -->|'A' exists!| Error[CRASH: Cycle Detected]
```

### C. Scopes: Singleton vs Prototype
*   **Singleton (Default)**: Created once, cached in `Map<Class, Object>`. Shared by everyone.
*   **Prototype**: Created new every time. **NEVER** cached.
*   **Memory Leak Risk**: If you put Prototypes in the Singleton Map, the Map grows forever.

## 5. Summary Checklist
- [x] **In-Memory Cache**: `Map<Class, Object>`
- [x] **Recursion**: `getBean` calls `createInstance` calls `getBean`...
- [x] **Reflection**: Dynamic instantiation without `new` keyword.
- [x] **Cycle Safety**: `Set<Class>` guard.
- [x] **Scopes**: Conditional caching.
