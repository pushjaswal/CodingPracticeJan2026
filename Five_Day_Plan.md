# 5-Day OpenAI System/Coding Prep Strategy

**Goal:** Recover muscle memory, master "curveball" topics (CSP, Distributed Algos), and peak for the OpenAI coding interview in 5 days.

## 🛑 The "Curveball" Strategy
The "obscure" questions you faced are actually **Standard CS Principles** applied to **Systems**.
*   **Crossword** = **Constraint Satisfaction Problem (CSP)**. It's just Backtracking + Heuristics.
*   **Converge Cast** = **Distributed Tree Traversal**. It's just Post-Order Traversal + Async Events.

**Your secret weapon:** Don't memorize the problem. Memorize the **pattern**.

---

## 📅 Day 1: Muscle Memory Reboot (Core Coding) - ✅ COMPLETED
**Goal:** Get your hands dirty again. Re-implement the basics to kill the rust.
*   **Review:** Read your `InterviewPrepTasks.md` and `LearningNotes.md`.
*   [x] **transactions:** Re-implement `KVStore` `begin/commit/rollback` from memory. Verify you handle the "Merge" logic correctly.
*   [x] **concurrency:** Re-implement `ThreadSafeLRUCache`. Focus on `ReentrantLock` vs `synchronized`.
*   **Key Insight Check:**
    *   **ThreadLocal:** Used to isolate transactions per thread so they don't block each other or corrupt state.
    *   **ReentrantLock:** Used in LRU because `get()` is a write op (moves to head), and ReadWriteLock is slower when readers also write.

## 📅 Day 2: The "Heuristics" Curveball (CSP & Search) - ✅ COMPLETED
**Goal:** Master the triggers for "obscure" optimization questions.
*   **Concept:** **Constraint Satisfaction Problems (CSP)**.
    *   Used for: Scheduling, Crosswords, Dependency Resolution (Build Systems).
    *   **Optimization 1: MRV (Minimum Remaining Values)**. Pick the variable with the *fewest* legal moves left (Fail-fast).
    *   **Optimization 2: LCV (Least Constraining Value)**. Pick the value that leaves the *most* options open for others.
    *   **Optimization 3: Forward Checking**. When you pick a value, update neighbors' domains immediately.
*   **Practice Task:**
    *   [x] Implement **Sudoku Solver** or **N-Queens**.
    *   [x] **Level Up:** Apply **MRV** to your solver. Measure the speedup.

## 📅 Day 3: The "Distributed" Curveball (Async & Events) - ✅ COMPLETED
**Goal:** Handle "Event-based" distributed systems questions without freezing.
*   **Concept:** **Converge Cast / Aggregation**.
    *   In a tree (or DAG), leaves send data to parents. Parents wait for ALL children before sending to their parent.
    *   **The Code Pattern:** `Map<NodeId, Set<ChildId>> pendingChildren`.
    *   **The Event:** `onMessage(payload)`.
*   **Practice Task:**
    *   [x] **Simulated Distributed System:** Create a `Node` class with a `Queue<Message>`.
    *   [x] **Task:** Implement "Count Total Nodes" where each node only knows its neighbors.
    *   [x] **Async Logic:** Node A sends "PING" to neighbors. Neighbors reply "PONG(count)". A sums them up.

## 📅 Day 4: Practical Systems (OpenAI Specials) - ✅ COMPLETED
**Goal:** Nail the "Practical" aspect (Iterators, File Systems, Text Editors).
*   **Review:** `filesystem` and `texteditor` code.
*   **Practice Task:**
    *   [x] **Resumable File Search:** Combine `FileSystem` and `Iterator`.
    *   [x] *Problem:* Write a class that searches for files ending in `.java`, but can be paused and resumed (serialized).
    *   [x] *Why?* Tests State Machines + Recursion conversion to Stack.

## 📅 Day 5: Mock & Polish - ✅ COMPLETED
**Goal:** Synthesis.
*   **Mock Interview:** Run a full 45-min session.
*   [x] **Code Challenge:** "Design an In-Memory Build System (Make)".
    *   [x] *Needs:* Dependency Graph (DAG) + Topo Sort + Concurrency (Parallel Builds).
    *   [x] *Connects:* Graphs + CSP (ordering) + Concurrency.
    *   [x] *Outcome:* Success! 1619ms parallel build vs 2100ms sequential.
