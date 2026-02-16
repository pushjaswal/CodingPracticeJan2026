# System Design: Distributed Message Broker (Kafka-like) 📨

**Level**: Principal Engineer / Staff+
**Scope**: Design a high-throughput, persistent commit log service (like Apache Kafka or Pulsar).

---

## 1. Requirements 📉

### 1.1 Functional Requirements
*   **Pub/Sub**: Producers write messages; Consumers read them.
*   **Persistence**: Messages must be stored on disk for a retention period (e.g., 7 days).
*   **Ordering**: Strict order (FIFO) must be guaranteed *within a partition*.
*   **At-Least-Once Delivery**: No message loss; duplicates are acceptable.

### 1.2 Non-Functional Requirements
*   **Throughput**: 1 Million msg/sec per node ("Firehose").
*   **Latency**: < 10ms for Publish avg.
*   **Durability**: Data must survive node failures (Replication Factor 3).
*   **Scalability**: Must scale horizontally to Petabytes of data.

---

## 2. Architecture: The Log Structure 🪵

We do **not** use a database (B-Tree). We use an Append-only Log (WAL).

### 2.1 High-Level Diagram

```mermaid
graph TD
    subgraph "Clients"
        Prod[Producer]
        ConsGroup[Consumer Group]
    end

    subgraph "Broker Cluster (Zookeeper/Raft)"
        Broker1["Broker 1 (Leads Part 1)"]
        Broker2["Broker 2 (Leads Part 2)"]
        Broker3["Broker 3 (Follower)"]
    end
    
    subgraph "Storage Layer"
        Log1[Partition 1 Log]
        Log2[Partition 2 Log]
    end

    Prod -->|"1. Push (Key=UserID)"| Broker1
    Broker1 -->|"2. Append"| Log1
    Broker1 -.->|"3. Replicate"| Broker2
    Broker1 -.->|"3. Replicate"| Broker3
    
    ConsGroup -->|"4. Pull (Offset=50)"| Broker1
    Broker1 -->|"5. Zero-Copy Send"| ConsGroup
```

### 2.2 Data Model: Topic -> Partition -> Segment
*   **Topic**: Logical stream (e.g., `clicks`).
*   **Partition**: Physical shard (`clicks-0`, `clicks-1`). Unit of parallelism.
*   **Segment**: File on disk (`0000.log`, `1000.log`). Rolling files to allow deletion of old data.

---

## 3. Deep Dive: Storage & Throughput 🚀

How do we achieve 1M TPS on a spinning disk?

### 3.1 Sequential I/O
*   **Random Access**: Hard drives are slow (10ms seek).
*   **Sequential Append**: Hard drives are fast (100MB/s).
*   **Design**: We *only* append to the end of the active segment file. We never modify old blocks.

### 3.2 Zero-Copy Networking (`sendfile`)
*   **Traditional Read**: Disk -> Kernel Buffer -> User Buffer -> Kernel Socket Buffer -> NIC. (4 copies).
*   **Zero Copy**: Disk -> Kernel Buffer -> NIC. (2 copies, CPU bypass).
*   **Impact**: We reduce CPU usage by 60%, making the broker Network-Bound, not CPU-Bound.

---

## 4. Deep Dive: Replication & Consistency 👯‍♀️

We need durability without sacrificing too much speed.

### 4.1 ISR (In-Sync Replicas) Model
*   **Leader**: Handles all Reads/Writes for a partition.
*   **Followers**: Just fetch data from Leader.
*   **Commit Condition**:
    *   `acks=all`: The Leader waits for **all** replicas in the ISR list to ack before telling the Producer "Success".
    *   **High Watermark**: Consumers can only read up to the offset replicated to all ISRs. This prevents "Uncommitted Reads" (Dirty Reads).

### 4.2 Control Plane (Controller)
*   Used to rely on ZooKeeper. Modern Brokers use an internal **Raft** consensus (KRaft).
*   **Tasks**: Electing leaders when a Broker dies.
*   **Scale**: Metadata is cached in memory on every broker for fast routing.

---

## 5. Principal Extension: Tiered Storage (The "Infinite" Log) ♾️

Storing 7 years of logs on potentially expensive NVMe SSDs is bankrupting.

### 5.1 Architecture: Hot vs. Cold
*   **Hot Storage (Local Disk)**: Last 4 hours of data. Fast for Real-time consumers.
*   **Cold Storage (S3/GCS)**: Everything else.
    *   *Mechanism*: When a Segment is "rolled" (closed), a background thread uploads it to S3.
    *   *Trimming*: We delete the local file, leaving a tiny "Skeleton" metadata pointer.
*   **Read Path**: If a consumer asks for Offset 0 (from last year), the Broker streams it directly from S3 to the consumer.
    *   *Result*: Effectively infinite retention for $0.02/GB.

---

## 6. Core API & Data Models 💻

### 6.1 Binary Protocol (Custom TCP)
HTTP/JSON is too slow (parsing overhead). We use a framed binary protocol.

```protobuf
// Request Header
message RequestHeader {
  int16 api_key = 1;      // e.g., Produce
  int16 api_version = 2;  // e.g., v4
  int32 correlation_id = 3;
  string client_id = 4;
}

// Produce Request (Batch)
message ProduceRequest {
  string topic_name = 1;
  int32 partition_id = 2;
  bytes message_set_gzip = 3; // Batched & Compressed
}
```

### 6.2 The Log Index (Sparse Index)
To find "Offset 1050" quickly in a 1GB file involves a **Sparse Index**.
*   We map `Offset -> Physical Byte Position` every 4KB.
*   *Query*: Find Offset 1050.
*   *Index*: `1000 -> Byte 500`.
*   *Scan*: Jump to Byte 500, scan sequential until 1050.
*   *RAM Usage*: Tiny (fits in OS Page Cache).

---

## 7. Summary for the Interview
1.  **Sequential I/O**: "Disk is not slow if you don't seek."
2.  **Zero-Copy**: "I optimized the data path to bypass User Space."
3.  **Tiered Storage**: "I separated Compute (Brokers) from Storage (S3) to save 90% cost."
