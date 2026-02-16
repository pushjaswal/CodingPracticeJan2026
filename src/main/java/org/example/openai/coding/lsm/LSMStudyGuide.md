# Log-Structured Merge (LSM) Tree: The Study Guide

## 1. High-Level Concept
The LSM Tree is the engine behind modern write-heavy databases like **Cassandra**, **RocksDB**, **LevelDB**, and **DynamoDB**.

**The Core Philosophy:**
*   **Sequential Writes are Fast**: Writing to the end of a file is much faster than jumping around (classic B-Tree).
*   **Immutability**: Once data is written to disk (SSTable), it is never modified. Updates are just new writes. Deletes are "Tombstones" (markers).

## 2. The Architecture
### A. The Components
1.  **WAL (Write Ahead Log)**: (Not implemented in our toy version, but crucial). Appends every mutation to a log file for crash recovery *before* touching memory.
2.  **MemTable**: In-memory sorted buffer (Red-Black Tree / SkipList). Serves reads and writes.
3.  **SSTable (Sorted String Table)**: Immutable file on disk. Created when MemTable is full.
4.  **Compaction**: Background process that merges SSTables to remove duplicates and dead data.

### B. The Write Path
```mermaid
graph LR
    Client -- "Put k,v" --> WAL["Write Ahead Log"]
    WAL --> MemTable["MemTable RAM"]
    MemTable -- "Full?" --> Immutable["Immutable MemTable"]
    Immutable -- "Flush Thread" --> Disk["SSTable File"]
```

### C. The Read Path
```mermaid
graph TD
    Client -- "Get k" --> MemCheck{"Check MemTable"}
    MemCheck -- "Found?" --> Return["Return Value"]
    MemCheck -- "Not Found?" --> DiskCheck{"Check SSTables"}
    
    DiskCheck -- "Bloom Filter check" --> BF["Bloom Filter"]
    BF -- "Possibly Present" --> Scan["Binary Search in File"]
    Scan -- "Found" --> Return
    Scan -- "Not Found" --> NextFile["Check Next SSTable"]
```

## 3. Deep Dives

### A. Async Flush (Concurrency) to Avoid Stalls
We implemented the **"Swap and Flush"** pattern to avoid blocking writes while saving to disk.

```mermaid
sequenceDiagram
    participant Writer Thread
    participant Flush Thread
    participant Disk

    Note over Writer Thread: MemTable Full!
    Writer Thread->>Writer Thread: 1. Swap Mutable -> Immutable
    Writer Thread->>Writer Thread: 2. Create new Mutable
    Writer Thread->>Flush Thread: 3. Trigger Async Task
    Writer Thread->>Writer Thread: 4. Continue writing to New Mutable
    
    Flush Thread->>Disk: Write Immutable to .sst file
```

### B. Compaction (Merge Sort)
Since we simply dump files, `k1` might exist in `file1.sst` (old value) and `file2.sst` (new value). To save space and speed up reads, we merge them.

**Algorithm: K-Way Merge Sort**
1.  Open pointers to all SSTables.
2.  Use a **Min-Heap (Priority Queue)** to find the smallest key among all files.
3.  Write the smallest key to a new file.
4.  If multiple files have the same key, pick the one with the **latest timestamp**.

```mermaid
graph TD
    File1[SSTable 1: k1, k5, k10] --> Heap
    File2[SSTable 2: k1, k4, k12] --> Heap
    File3[SSTable 3: k2, k5, k9] --> Heap
    
    Heap[Min Heap] -->|Poll Smallest| Output[Compacted File]
    
    Note over Output: k1, k2, k4, k5, k9, k10, k12
```

## 4. Key Takeaways for Interviews
*   **Write Amplification**: Writes are fast (RAM), but Compaction re-writes data many times.
*   **Read Amplification**: We might have to check many files. (Solved by Bloom Filters).
*   **Space Amplification**: Old values and tombstones take space until compaction runs.
