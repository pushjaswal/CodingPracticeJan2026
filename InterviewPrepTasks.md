# OpenAI Staff/Principal Coding Prep

## Module 1: Core Coding (KV Store) - ✅ COMPLETED
- [x] Initial Implementation (Stack-based)
- [x] Optimization: Doubly Linked List for O(1) Commit
- [x] Concurrency: ThreadLocal Transactions
- [x] Retrospective & Documentation (`LearningNotes.md`)

## Module 2: High-Frequency Staff/Principal Topics
- [ ] **Rate Limiter (Token Bucket / Sliding Window)**
    - [x] Session 1: In-Memory Token Bucket (Logic)
    - [x] Session 2: Thread Safety (ReentrantLock vs Atomic)
    - [x] Session 3: Distributed (Redis + Lua Scripting).
- [x] **Distributed ID Generator (Snowflake)**
    - [x] Session 1: Bitwise Math Crash Course
    - [x] Session 2: Implementation (Shift & OR)
    - [x] Session 3: Handling Clock Skew
- [x] **Dependency Injection Container (The "Graph" Problem)**
    - [x] Session 1: Core Map & Recursion
    - [x] Session 2: Detecting Circular Dependencies (DFS)
    - [x] Session 3: Functional / Provider Pattern
- [x] **Log-Structured Merge (LSM) Tree**
    - [x] Session 1: MemTable (Red-Black Tree)
    - [x] Session 2: SSTable (Flush to Disk)
    - [x] Session 3: Compaction (Merge Sort)

- [x] Session 3: Compaction (Merge Sort)

## Module 3: High-Frequency OpenAI Questons (2024-2025)
> **Insight:** OpenAI interviews focus on *practical systems* over pure puzzles.
- [x] **Resumable / Templatized Iterators** (Very Common)
    - [x] Session 1: Basic List Iterator with Save/Load
    - [x] Session 2: Nested List Iterator (Stack-based)
    - [ ] *[REVISIT] Deep dive into Stack DFS logic*
- [ ] **In-Memory SQL Database**
    - [x] Session 1: Simple Map-based (Fast to write)
    - [x] Session 2: Object-Oriented (Table/Row locks, Thread-Safe)
- [x] **LRU Cache (The Classic)**
    - [x] Task: Uses Doubly Linked List + HashMap. (We used DLL in KV Store, so this will be fast).
    - [x] Optimization: Thread Safe (ReentrantLock).
- [x] **File System / `cd` Command**
    - [x] Task: Handle path resolution (`/a/../b`) and symbolic links.
- [x] **KV Store Serialize/Deserialize**
    - [x] Task: Handle special chars (newlines, colons) using Length-Prefixing.
    - [x] Task: Handle special chars (newlines, colons) using Length-Prefixing.
    - [x] Bonus: Streaming / Zero-Copy Implementation.
- [x] **Time Based Key-Value Store (LeetCode 981)**
    - [x] *Task:* Store multiple values per key with timestamps.
    - [x] *Constraint:* Timestamps strictly increasing (Append-Only).
    - [x] *Algo:* Map<Key, List<Entry>> + Binary Search (floor).

    - [x] *Constraint:* Timestamps strictly increasing (Append-Only).
    - [x] *Algo:* Map<Key, List<Entry>> + Binary Search (floor).
- [x] **Text Editor / Gap Buffer (Practical)**
    - [x] *Task:* Two Stacks implementation for Cursor (Left/Right).
    - [x] *Fix:* Off-by-one errors in cursor movement.
    - [x] *Task:* Undo/Redo Support (Command Pattern).
- [x] **Badge Access System (Karat Utility)**
    - [x] *Problem:* Find users who entered without exiting (or vice versa).
    - [x] *Why:* Classic Karat question. Tests HashMaps and Logic.
- [ ] **Snapshot Array (LeetCode 1146)**
    - *Why:* Directly mentioned in research. Variation of TimeKV Store.
    - *Algo:* List<TreeMap<SnapId, Value>> or Binary Search like 981.
- [ ] **Nested Iterator / Flattening (Python Style)**
    - *Why:* "Iterator classes" are explicitly mentioned in interview reports.
    - *Task:* Flatten a List of Lists (arbitrarily deep).

## Module 4: System Design & Architecture
- [x] **Design a Distributed Key-Value Store**
    - [x] *Topics:* Sharding (Consistent Hashing), Replication (RAFT), Tunable Consistency (Quorum).
- [ ] **Design an AI Model Deployment System (OpenAI Specific)**
    - *Topics:* GPU Scheduling, Model Registry, Inference Caching.
- [ ] **Design a Collaborative Document Editor**
    - *Topics:* OT vs CRDT, WebSockets, Change Logs.
