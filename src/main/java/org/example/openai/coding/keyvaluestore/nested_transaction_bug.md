# The "Commit Merge" Bug

This diagram shows why you must **merge** the child's undo log into the parent's log when a nested transaction commits. If you just discard it, the parent loses the ability to undo the child's changes.

### Scenario
1. **Parent** starts.
2. **Child** starts and sets `B=2`.
3. **Child** commits.
4. **Parent** rolls back.

### ❌ Incorrect Approach (Discarding Child Log)

```mermaid
sequenceDiagram
    participant Stack as Undo Stack
    participant Map as Data Map
    participant User

    Note over Stack, Map: Initial: Empty

    User->>Stack: begin() (Parent)
    Stack->>Stack: Push [BEGIN_1]

    User->>Stack: begin() (Child)
    Stack->>Stack: Push [BEGIN_2]

    User->>Map: set("B", 2)
    Map-->>Stack: Push Undo: (B=null)
    Note right of Stack: Stack: [BEGIN_1, BEGIN_2, (B=null)]
    Note right of Map: Map: {B=2}

    User->>Stack: commit() (Child)
    Note right of Stack: ❌ INCORRECT: Discards Child Log
    Stack->>Stack: Pop until BEGIN_2
    Note right of Stack: Stack: [BEGIN_1]
    Note right of Map: Map: {B=2} (Still has B)

    User->>Stack: rollback() (Parent)
    Stack->>Map: Replay Undo Log
    Note right of Stack: Replays logs after BEGIN_1... (None!)
    Note right of Map: Map: {B=2} (BUG! B should be gone!)
```

### ✅ Correct Approach (Merging/Flattening)

```mermaid
sequenceDiagram
    participant Stack as Undo Stack
    participant Map as Data Map
    participant User

    Note over Stack, Map: Initial: Empty

    User->>Stack: begin() (Parent)
    Stack->>Stack: Push [BEGIN_1]

    User->>Stack: begin() (Child)
    Stack->>Stack: Push [BEGIN_2]

    User->>Map: set("B", 2)
    Map-->>Stack: Push Undo: (B=null)
    Note right of Stack: Stack: [BEGIN_1, BEGIN_2, (B=null)]

    User->>Stack: commit() (Child)
    Note right of Stack: ✅ CORRECT: Merges Logs
    Stack->>Stack: Remove ONLY BEGIN_2
    Note right of Stack: Stack: [BEGIN_1, (B=null)]
    Note right of Map: Map: {B=2}

    User->>Stack: rollback() (Parent)
    Stack->>Map: Replay Undo Log
    Note right of Stack: Pop (B=null) -> Remove B from Map
    Note right of Map: Map: {} (Correct!)
```
