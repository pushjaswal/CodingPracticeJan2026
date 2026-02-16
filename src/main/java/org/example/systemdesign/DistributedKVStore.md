# System Design Interview Guide: Distributed Key-Value Store

This guide covers the design of a **Distributed Key-Value Store** (like DynamoDB, Cassandra, Riak), a fundamental question for Staff-level interviews.

---

## 1. Requirements Clarification

### Functional Requirements
*   **put(key, value)**: Store an object (byte array) associated with a key.
*   **get(key)**: Retrieve the object associated with the key.
*   **Configurable Consistency**: Allow clients to choose between strong and eventual consistency.

### Non-Functional Requirements
*   **High Availability**: System should continue to operate even if nodes fail. "Always Writable".
*   **Scalable**: Incremental scalability with no single point of bottleneck.
*   **Low Latency**: Read/Write latency < 10ms for 99th percentile.
*   **Fault Tolerance**: Should handle network partitions and disk failures gracefully.

---

## 2. The Core Design Decision: Leader vs. Leaderless
*   **Leader-Follower (Master-Slave)**: All writes go to one node.
    *   *Pros*: Simpler consistency (linearizability).
    *   *Cons*: Write bottleneck (scaling limits), Leader election downtime.
*   **Leaderless (High Availability - The Winner)**:
    *   Any node can accept valid reads and writes.
    *   *Pros*: **Maximum Availability**, higher write throughput, no single point of failure.
    *   *Cons*: Conflicts can arise (need Vector Clocks or LWW), only Eventual Consistency by default.

---

## 3. High-Level API Design

### Data Access API
```http
PUT /v1/data
Body: {
  "key": "user_123_cart",
  "value": "{...}",
  "context": "encoded_vector_clock",  // For conflict resolution
  "w": 1 // Write Quorum level (optional)
}

GET /v1/data/{key}?r=2
// Returns:
{
  "value": "{...}",
  "context": "new_vector_clock",
  "meta": { "version": 10 }
}
```

---

## 4. Data Model

### Core Entities
1.  **Key**: String/Bytes (The partition key).
2.  **Value**: Blob (Opaque to the store).
3.  **Metadata**:
    *   `Version`: Vector Clock or Timestamp.
    *   `TTL`: Time to Alive (optional).

### Storage Engine (Node Level)
Each node uses an **LSM Tree (Log-Structured Merge Tree)** (like RocksDB/LevelDB):
*   **MemTable**: In-memory buffer for fast sorted writes.
*   **SSTable**: Immutable on-disk files.
*   **WAL**: Write-Ahead Log for crash recovery.
*   *Why*: Optimizes for random write throughput, essential for write-heavy KV stores.

---

## 5. Architecture Diagram

```mermaid
graph TD
    subgraph "Clients"
        C1[Client App]
    end

    subgraph "Load Balancing"
        LB[Load Balancer]
        C1 --> LB
    end

    subgraph "KV Cluster (The Ring)"
        N1[Node 1]
        N2[Node 2]
        N3[Node 3]
        N4[Node 4]
        
        LB -->|"Route to Coordinator"| N1
        
        N1 -.->|"Gossip"| N2
        N2 -.->|"Gossip"| N3
        N3 -.->|"Gossip"| N4
        N4 -.->|"Gossip"| N1
        
        N1 -->|"Replicate"| N2
        N1 -->|"Replicate"| N3
    end
```

---

## 6. Critical Concepts (Must Apply)

### A. Consistent Hashing (Data Partitioning)
*   **Problem**: Adding/removing nodes in a standard `hash(key) % N` scheme causes massive data rebalancing.
*   **Solution**: Hash both keys and nodes onto a **Ring** (0 to 2^64).
*   **Virtual Nodes**:
    *   Each physical server maps to multiple points (tokens) on the ring.
    *   *Benefit*: Ensures uniform data distribution even with heterogeneous hardware.

### B. Replication & Quorum (CAP Theorem Trade-off)
*   **Tunable Consistency**:
    *   **N**: Replication Factor (e.g., 3).
    *   **W**: Write Quorum (nodes that must acknowledge write).
    *   **R**: Read Quorum (nodes that must respond to read).
*   **Formula**: If `R + W > N`, we get Strong Consistency (e.g., N=3, W=2, R=2).
*   **Dynamics**:
    *   Low W/R -> Low Latency, High Availability.
    *   High W/R -> Stronger Consistency, Higher Latency.

### C. Vector Clocks (Conflict Resolution)
*   **Problem**: In a leaderless system, two clients can update the same key concurrently on different nodes.
*   **Solution**: Track causality, not just "Latest Timestamp".
*   **Mechanism**: `{NodeA: 1, NodeB: 2}`.
    *   If Version A > Version B on all counters, A is newer.
    *   If counters are mixed (`{A:1, B:2}` vs `{A:2, B:1}`), it's a **Conflict**.
    *   **App Resolution**: Return *both* versions to client (siblings) and let the application merge (e.g., merge shopping carts).

---

## 7. Advanced Patterns

### A. Hinted Handoff (Write Availability)
*   **Scenario**: N=3, but one replica is down. We still want to accept the write (W=1).
*   **Mechanism**: The coordinator stores a "hint" locally ("This write belongs to Node C").
*   **Recovery**: When Node C comes back online, the coordinator replays the hint to C.

### B. Read Repair (Anti-Entropy)
*   **Mechanism**: When a client reads with R=2, if the coordinator sees different versions from replicas:
    1.  Determines the winner (Vector Clock or Timestamp).
    2.  Returns winner to client.
    3.  **Asynchronously** updates the stale replica with the new version.

### C. Gossip Protocol (Failure Detection)
*   **Problem**: How do nodes know who is alive without a central registry (Zookeeper)?
*   **Solution**: Epidemic protocol.
    *   Every second, each node picks a random other node and exchanges state ("I'm alive", "Node X is dead").
    *   Information propagates cluster-wide in `O(log N)` time.

---

## 8. Edge Cases & Resilience

1.  **Sloppy Quorum**: If "home" nodes are down, write to *any* reachable node (hinted handoff) to maintain availability, sacrificing durability guarantees temporarily.
2.  **Data Hotspots**: A single key ("Justin Bieber") gets too much traffic.
    *   *Mitigation*: Add a cache layer (Memcached/Redis) in front, or replicate that specific key to *more* than N nodes.
3.  **Merkle Trees**: Used for active anti-entropy. Efficiently compare data between nodes to find differences without sending the entire dataset.
