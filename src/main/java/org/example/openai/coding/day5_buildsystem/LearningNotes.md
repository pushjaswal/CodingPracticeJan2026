# Day 5: In-Memory Build System (The "Boss" Level) 🏗️

> **The Question:**
> "Design a `BuildSystem` class. Input is a list of tasks with dependencies (e.g., A needs B and C). Implement `build(taskId)` to execute the target and its prerequisites in the correct order, running independent tasks in **PARALLEL**."

---

## 1. The Core Data Structure: DAG 🕸️
*   **Directed Acyclic Graph**.
*   **Nodes:** Tasks.
*   **Edges:** Dependencies. `A -> B` means "A depends on B" (so B must finish before A starts).

## 2. Strategies

### A. Simple Topological Sort (Linear) 🐢
*   Calculate In-Degrees.
*   Run tasks with In-Degree 0.
*   This works, but it runs `B` then `C` sequentially, even if they are independent.

### B. Parallel Execution (Kahn's Algo + ThreadPool) 🚀
*   **Step 1:** Calculate In-Degrees for the *relevant subgraph* (all dependencies of Target).
*   **Step 2:** Push 0-in-degree nodes to a `Queue`.
*   **Step 3:** Use a `ThreadPoolExecutor`.
    *   Workers pull tasks from Queue.
    *   Execute Task.
    *   On completion, decrement `inDegree` of parents.
    *   If `inDegree` becomes 0, push Parent to Queue.

---

## 3. Java Tools
*   `Map<String, List<String>> adj`: Adjacency List (Reverse graph: Dependency -> Dependent helps for triggering).
*   `Map<String, Integer> inDegree`: Count of remaining dependencies.
*   `ExecutorService`: For running tasks asynchronously.
*   `CompletableFuture`: Alternative functional approach.

For this interview, the **Kahn's Algorithm + Executor** approach is the gold standard because it demonstrates low-level understanding of concurrency and graph theory.
