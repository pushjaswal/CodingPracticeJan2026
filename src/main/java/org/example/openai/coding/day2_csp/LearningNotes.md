# Day 2: Constraint Satisfaction Problems (CSP) 🧩

> **The "Obscure" Question Decoder:**
> When an interviewer asks a "Crossword", "Sudoku", or "Scheduling" question, they are checking if you know **Smart Backtracking**.
>
> *   **Naive Backtracking:** $O(B^N)$ (Branching factor ^ Depth). Fails for large N.
> *   **CSP Backtracking:** Uses **Heuristics** to prune the tree early.

---

## 1. The Core Heuristics (The "Why")

### A. Minimum Remaining Values (MRV) - "Fail Fast" ⚡
*   **Rule:** When choosing *which variable* to assign next, pick the one with the **fewest legal options**.
*   **Why?** If a cell has only 1 option, you MUST fill it now. If it has 0 options, you just found a dead end immediately (pruning the tree).
*   **Example (Sudoku):**
    *   Cell (0,0): Options [1, 2, ... 9] -> Size 9.
    *   Cell (5,5): Options [3] -> Size 1.
    *   **Pick (5,5) first!**

### B. Least Constraining Value (LCV) - "Fail Smart" 🧠
*   **Rule:** When choosing *which value* to try for a variable, pick the one that rules out the **fewest options** for neighbors.
*   **Why?** You want to leave the door open for future assignments to succeed.

### C. Forward Checking
*   **Rule:** Whenever you assign a value `X` to variable `A`, immediately look at all neighbors of `A` and remove `X` from their possible options.
*   **Observation:** If any neighbor's options drop to 0, **backtrack immediately**. Don't wait to recurse down to it.

---

## 2. The Skeleton: Sudoku Solver

We will implement a Sudoku Solver.
1.  **Level 1 (Naive):** Simple Backtracking. Iterate 0..81. Try 1..9.
2.  **Level 2 (MRV):** Instead of `row, col + 1`, search for the empty cell with smallest domain.

This exact logic applies to **Crossword Generation** (Select slot with fewest matching words) and **Dependency Resolution** (Select library with fewest versions).
