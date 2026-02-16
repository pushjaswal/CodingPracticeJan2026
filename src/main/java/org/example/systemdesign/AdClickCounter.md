# System Design Interview Guide: Ad Click Counter (Billing Accuracy)

This guide covers the design of a **Financial Accuracy Pipeline** (Ad Tech / View Counting).
This is a "Hard Consistency & Deduplication" problem.

> **Note**: Unlike "Metrics" (where 99% accuracy is fine), "Billing" requires **100.000%** accuracy. Overcharging advertisers gets you sued. Undercharging loses revenue.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Ingestion**: Track Ad Clicks (`click_id`, `ad_id`, `user_id`, `timestamp`).
*   **Aggregation**: Count clicks per `ad_id` every minute.
*   **Billing**: Deduplicate clicks. (Same user clicking twice in 1s = 1 charge).
*   **Fraud**: Basic fraud detection (Bot farms).

### Non-Functional Requirements
*   **Accuracy**: **Exactly-Once**. No duplicates. No lost data.
*   **Throughput**: 100k clicks/sec (lower than metrics, but higher value).
*   **Latency**: Billing can be delayed (minutes), but Fraud detection needs to be fast.

---

## 2. Core Architecture: The "Kappa" Architecture 🌊
*   **Lambda (Old)**: Batch Layer (Hadoop) + Speed Layer (Storm). Complex to merge.
*   **Kappa (Modern)**: **Everything is a Stream**.
    *   We use **Kafka** as the "Immutable Log of Truth".
    *   We can replay the log to fix bugs. System = Code(Log).

### Architecture Diagram

```mermaid
graph TD
    subgraph "Client"
        Browser
    end

    subgraph "Ad Serving Plane (Impression)"
        AdServer[Ad Server]
        CampaignDB[("Campaign DB<br/>(Postgres)")]
    end
    
    subgraph "Security"
        KMS[("KMS / Vault<br/>(HMAC Secrets)")]
    end
    
    subgraph "Ingestion Plane (Click)"
        LB[Load Balancer]
        ClickSvc["Click Service<br/>(Verify Sig)"]
        AdCache[("Ad Cache<br/>(Redis/DynamoDB)")]
        Kafka[("Kafka<br/>(Topic: raw_clicks)")]
    end
    
    subgraph "Processing Plane (Flink Cluster)"
        JM["JobManager<br/>(Coordinator)"]
        subgraph "Worker Nodes"
            TM1["TaskManager 1<br/>(Dedup/Fraud)"]
            TM2["TaskManager 2<br/>(Dedup/Fraud)"]
        end
        Rocks1[("RocksDB<br/>(State)")]
        Rocks2[("RocksDB<br/>(State)")]
        
        TM1 --> Rocks1
        TM2 --> Rocks2
    end
    
    subgraph "Storage"
        BillingDB[("Billing DB<br/>(Postgres)")]
        Checkpoint[("S3 / HDFS<br/>(Checkpoints)")]
        OLAP[("Data Warehouse")]
    end
    
    %% Impression Flow
    AdServer -->|"1. Fetch Secret"| KMS
    AdServer -->|"2. Render Signed HTML"| Browser
    CampaignDB -.->|"CDC Sync"| AdCache
    
    %% Click Flow
    Browser -->|"3. GET /click?sig=..."| LB
    LB --> ClickSvc
    ClickSvc -.->|"4a. Fetch Secret"| KMS
    ClickSvc <-->|"4b. Get Target URL"| AdCache
    ClickSvc -.->|"4c. 302 Redirect"| Browser
    
    %% Processing Flow
    ClickSvc -->|"5. Produce"| Kafka
    Kafka -->|"6. Consume"| TM1
    Kafka -->|"6. Consume"| TM2
    
    TM1 -->|"7. Transactional Write"| BillingDB
    TM2 -->|"7. Transactional Write"| BillingDB
    
    TM1 -.->|"Async Backup"| Checkpoint
    TM2 -.->|"Async Backup"| Checkpoint
    
    Kafka -.->|"Archival"| OLAP
```

---

## 3. The "Money" Problem: Exactly-Once Semantics 🎯
How do we ensure we charge $1.00 exactly, even if a server crashes?

### Step A: Idempotency Keys (The Client)
*   Client generates a `UUID` for every click.
*   Retries send the **same UUID**.
*   Server checks Redis: `if (seen(uuid)) return 200 OK;`
*   *Result*: Network retries don't double-charge.

### Step B: Flink Deduplication (The Stream)
*   Flink keeps a State: `Map<ClickID, Boolean>`.
*   Input: `[ID: A, ID: B, ID: A (duplicate)]`.
*   Output: `[ID: A, ID: B]`.
*   *Challenge*: Storing billions of IDs?
    *   *TTL*: Only store IDs for 1 hour. If a duplicate comes 2 hours later, we might count it (acceptable risk vs storage cost).

### Step C: Transactional Sinks (The Database)
*   Flink uses **Two-Phase Commit (2PC)**.
*   It doesn't "commit" the count to Postgres until the checkpoint is successful.
*   If Flink crashes mid-write, the DB transaction rolls back.

---

## 4. Lambda vs Kappa: Why we chose Kappa 🏛️
*   **Lambda Architecture**:
    *   Run a **Batch Job** (Spark) every night to calculate "True Billing".
    *   Run a **Stream Job** (Flink) for "Real-time Dashboard".
    *   *Problem*: You have two codebases. `Total = Batch + Stream`. Debugging is a nightmare.
*   **Kappa Architecture**:
    *   **Log is Truth**: Kafka holds data for 30 days.
    *   **Reprocessing**: Need to fix a bug? Spin up a *new* Flink job, replay Kafka from T=0.
    *   *Result*: One codebase. Immediate consistency.

---

## 5. Deep Dive: Signed Redirects & Metadata 🔐
*   **Where is the URL stored?**
    *   We introduce an **Ad Campaign Cache** (Redis) in the Ingestion Layer.
    *   **Map**: `ad_id_123 -> https://nike.com/shoes`
*   **Populated By**: The "Ad Management UI" (Control Plane). When Nike creates an ad, it writes to Postgres, which CDC-streams to Redis.

### The HMAC Secret & Workflow 🗝️
*   **The Secret**: A high-entropy string (e.g., `hmac_key_2024`). Stored in **AWS KMS / Vault**.
*   **The Workflow**:
    1.  **Impression (Ad Server)**:
        *   User visits `nytimes.com`.
        *   Ad Server decides to show "Nike Ad".
        *   Ad Server fetches `Secret` from KMS.
        *   Generates `Signature = HMAC(Secret, ad_id=123 + expiry=10:05)`.
        *   Renders HTML: `<a href="api.myapp.com/click?ad=123&sig=abc...">`.
    2.  **Click (Click Service)**:
        *   User clicks the link.
        *   Click Service fetches `Secret` from KMS (cached in memory).
        *   Validates `HMAC(Secret, params) == sig`.
        *   **Valid**: Redirect to `nike.com`. **Invalid**: 403 Forbidden.



---

## 6. Storage: OLTP vs OLAP 💾
*   **Billing DB (OLTP)**: Postgres/MySQL.
    *   Needs **ACID**. "Update Budget set remaining = remaining - cost".
    *   Row-level locks.
*   **Analytics Code (OLAP)**: Snowflake/BigQuery.
    *   "Show me click trends over 1 year".
    *   We just dump raw Kafka events to S3 (Parquet format) for this.
