# Stack Evolution During Commit

This diagram traces the `Stack` state to explain why order matters and how the "Merge" works.

### Scenario
1.  **Parent** Transaction Active.
2.  **Child** Transaction performs: `set(A)`, `set(B)`.
3.  **Child** Commits.

### The Flow (Correct Merge)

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

### The Bug in `addAll(localStore)`

Your `localStore` stack looks like: `[Undo_B, Undo_A]` (Bottom -> Top).
When you do `addAll`, it iterates from Bottom to Top:
1. Adds `Undo_B`
2. Adds `Undo_A`

Resulting Stack: `[..., Undo_B, Undo_A]` (Top is `Undo_A`).
**Problem:** When you `rollback`, you will undo `A` first. But `B` happened *after* `A`, so you should undo `B` first!
