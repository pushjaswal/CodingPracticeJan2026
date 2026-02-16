# System Design Interview Guide: Metrics Aggregator (Datadog / StatsD)

This guide covers the design of a **High-Scale Observability Platform**.
This is a "Write-Heavy Ingestion & Aggregation" problem.

> **Note**: Unlike Twitter (Read-Heavy), Metrics systems are **Write-Heavy**. Millions of servers emit metrics every 10 seconds. The challenge is ingesting 100M events/sec without crashing.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Ingestion**: Collect metrics (Counters, Gauges, Histograms) from millions of services.
*   **Query**: Dashboarding. Retrieve aggregated data (e.g., "Avg CPU utilization for Service X over last 1 hour").
*   **Tags/Dimensions**: Filter by `region=us-east-1`, `host=i-123`.

### Non-Functional Requirements
*   **Throughput**: 100 Million writes per second.
*   **Latency**: Design for Availability (AP). Losing a few data points is better than blocking the application.
*   **Freshness**: Metrics should appear on dashboard within 30 seconds.

---

## 2. Core Protocol Decision: Push vs. Pull 🔌
*   **Pull (Prometheus)**:
    *   Server "scrapes" `/metrics` endpoint on every client.
    *   *Pro*: Easier to detect dead clients. No "flooding".
    *   *Con*: Hard to scale central scraper. Bad for ephemeral jobs (Lambda).
*   **Push (StatsD / Datadog - Chosen)**:
    *   Client "fires and forgets" UDP packets to collector.
    *   *Pro*: Simple for clients. Works for short-lived tasks.
    *   *Con*: Can overwhelm the server (DDoS). Need sampling.

---

## 3. High-Level Architecture

### The Components
1.  **Telegraf / Sidecar**: Runs on client host. Buffers metrics (UDP) and batches them (TCP/HTTP) to backend.
2.  **Ingestion Service**: Stateless gatekeeper. Auth & Validation. Pushes to Kafka.
3.  **Stream Processor (Flink/Spark)**: The brain. Aggregates raw points into "Windows" (10s, 1m).
4.  **Time Series DB (TSDB)**: Optimized storage (Cassandra/Influx/Bigtable).
5.  **Query Service**: Powers the dashboards.

### Architecture Diagram

```mermaid
graph TD
    subgraph "Client Host"
        App[Application]
        Sidecar[Telegraf Sidecar]
    end
    
    subgraph "Ingestion Plane"
        LB[Load Balancer]
        Gateway["Ingestion Service<br/>(Stateless Go)"]
        Kafka[("Kafka<br/>(Raw Events)")]
    end
    
    subgraph "Aggregation Plane (Flink Cluster)"
        JM["JobManager<br/>(Coordinator)"]
        subgraph "Worker Nodes"
            TM1["TaskManager 1"]
            TM2["TaskManager 2"]
        end
        Rocks1[("RocksDB<br/>(Local State)")]
        Rocks2[("RocksDB<br/>(Local State)")]
        
        TM1 --> Rocks1
        TM2 --> Rocks2
    end
    
    subgraph "Storage & Read"
        TSDB[("TSDB<br/>(Cassandra/Bigtable)")]
        Checkpoint[("S3 / HDFS<br/>(Checkpoints)")]
        QuerySvc[Query Service]
        Dashboard[Grafana / UI]
    end
    
    App -->|"1. UDP Packet"| Sidecar
    Sidecar -->|"2. Batch HTTP"| LB
    LB --> Gateway
    Gateway -->|"3. Produce"| Kafka
    
    Kafka -->|"4. Consume Partitions 1-50"| TM1
    Kafka -->|"4. Consume Partitions 51-100"| TM2
    
    TM1 -->|"5. Write Rollup"| TSDB
    TM2 -->|"5. Write Rollup"| TSDB
    
    TM1 -.->|"Async Backup"| Checkpoint
    TM2 -.->|"Async Backup"| Checkpoint
    
    Dashboard -->|"6. Select Avg(CPU)"| QuerySvc
    QuerySvc -->|"7. Read Rollup"| TSDB
```

---

## 4. Aggregation Strategy (The "Rollup" Pattern) 📦
You cannot store 100M raw points per second.
*   **Raw**: `(t=10:00:01, cpu=50)`, `(t=10:00:02, cpu=55)`...
*   **Rollup**: We aggregate data into **Resolution Tiers**:
    1.  **Raw (10s)**: Keep for 24 hours.
    2.  **1-Minute**: Keep for 30 days.
    3.  **1-Hour**: Keep for 1 year.
*   **How**: Flink reads window of 10s -> Calcs Avg/Max/Min -> Writes 1 row to TSDB.
*   *Benefit*: Reduces storage cost by 100x.

---

## 5. Storage Schema (TSDB Internals) 💾
Relational DBs fail here. We need a "Wide Column Store" (Cassandra/Bigtable).
*   **Partition Key**: `MetricName + TimeBucket` (e.g., `cpu_usage_2023-10-25`).
*   **Clustering Key**: `Timestamp + Tags`.
*   **Optimization (Gorilla/Delta Encoding)**:
    *   T1: 100, T2: 102, T3: 104.
    *   Store: `100, +2, +2`. (Uses massive compression).

---

## 6. Staff Level Challenge: Cardinality Explosion 💥
*   **The Problem**: User adds a tag `container_id=UUID`.
    *   Metric: `http_requests_total`.
    *   Series: `http_requests_total{container_id=abc}`...
    *   If you have 1M containers, you have 1M time series. Indexing this metadata kills the DB.
*   **The Guardrail**:
    *   **Limit**: Max 50 tags per metric.
    *   **Allowlist**: Only allow low-cardinality tags (Region, Env). Block High-Cardinality (UserID, ContainerID) unless aggregation is pre-configured.

---

## 7. Deep Dive: Histograms & Percentiles 📊
*   **Problem**: You can't average percentiles. `Avg(P99) != Global P99`.
*   **Solution**: **T-Digest** or **HdrHistogram**.
    *   We store a *probabilistic data structure* (sketch) that approximates the distribution.
    *   This allows merging 10 histograms from 10 servers to get a global P99 error rate.

## 8. Deep Dive: Stream Processing (Flink & Watermarks) 🌊
### Flink Internals Diagram
```mermaid
graph LR
    subgraph "Flink Job Pipeline"
        Source[Kafka Source] --> Watermark["Watermark Gen<br/>(Lag Tolerance)"]
        Watermark --> Window["Window Operator<br/>(Tumbling 10s)"]
        Window -->|"Trigger"| Agg["Aggregator<br/>(Sum/Min/Max)"]
        Agg --> Sink[TSDB Sink]
    end
```
*   **Why Flink?**: It supports **Stateful** processing (holding 10s of data in memory) and **Exactly-Once** semantics.
*   **The Window**: A logical bucket. "Count all errors between 12:00:00 and 12:00:10".
*   **The Problem**: "Late Data". Event from 12:00:05 arrives at 12:00:15 due to network lag.
*   **The Fix: Watermarks**:
    *   A Watermark `W(T)` means "We are confident we have seen everything up to time T".
    *   Rule: If `EventTime < Watermark`, the event is "Late".
    *   *Strategy*: We wait 5 seconds (tolerance). If event arrives 6s late, we drop it (or send to side-output).

## 10. Deep Dive: Flink Cluster & Fault Tolerance (The "Magical" Part) 🪄
*   **User Question**: "How does it handle accuracy and disk storage?"
*   **The Architecture**:
    *   **JobManager**: The "Brain". Coordinates checkpoints.
    *   **TaskManagers**: The "Workers". They hold the *local state* (e.g., current window sum) in fast memory/disk (RocksDB).
    *   **Distributed Storage (S3/HDFS)**: The "Safety Net".

### Flink Cluster Diagram
```mermaid
graph TD
    subgraph "Flink Cluster"
        JM["JobManager<br/>(Coordinator)"]
        
        subgraph "Worker Nodes"
            TM1["TaskManager 1<br/>(Partitions 1-50)"]
            TM2["TaskManager 2<br/>(Partitions 51-100)"]
        end
        
        TM1 -- "1. Local State (Fast)" --> Rocks1[("RocksDB<br/>Local SSD")]
        TM2 -- "1. Local State (Fast)" --> Rocks2[("RocksDB<br/>Local SSD")]
    end
    
    subgraph "Distributed Storage (S3 / HDFS)"
        Checkpoint[("Checkpoint Store<br/>Persistent Backup")]
    end
    
    JM -- "2. Trigger Checkpoint" --> TM1
    JM -- "2. Trigger Checkpoint" --> TM2
    
    TM1 -.->|"3. Async Upload"| Checkpoint
    TM2 -.->|"3. Async Upload"| Checkpoint
```

*   **How Accuracy Works (Exactly-Once)**:
    *   **The Checkpoint**: Every 10 seconds, the JobManager says "Freeze!".
    *   All TaskManagers save their current variables (Sums, Counts) to S3.
    *   **Crash Recovery**: If TM1 dies, a new node starts, downloads the last Checkpoint from S3, and replays Kafka events from that point.
    *   *Result*: No data is double-counted. No data is lost.

## 9. Deep Dive: The Sidecar Pattern (Telegraf) 🏎️

*   **Why not send to Kafka directly?**
    1.  **Coupling**: Your app shouldn't know about Kafka brokers/auth.
    2.  **Performance**: Sending 1 metric = 1 TCP handshake is slow.
    3.  **Tags**: Telegraf automatically adds `host=i-1234` to every metric.
*   **Batching**: Telegraf listens on `localhost:8125` (UDP). It collects 1,000 packets, compresses them (Snappy), and sends **One HTTP POST** to the Backend. This increases throughput by 100x.
*   **Universal Adapter**: It accepts StatsD, Prometheus, JSON, and outputs to Kafka, InfluxDB, CloudWatch. It decouples App from Infra.

