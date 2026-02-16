# System Design Interview Guide: URL Shortener (TinyURL / Bitly)

This guide covers the design of a **Read-Heavy Global Service**.
This is a "Global ID Generation & Caching" problem.

> **Note**: Unlike "Chat" (Write-Heavy) or "Billing" (Accuracy), this system is **Read-Heavy** (100 Reads : 1 Write). The challenge is **Latency** (< 100ms globally).

---

## 1. Requirements Clarification

### Functional Requirements
*   **Shorten**: Input `long_url` -> Output `https://sho.rt/Ab3Cd`.
*   **Redirect**: Input `https://sho.rt/Ab3Cd` -> 301/302 Redirection to `long_url`.
*   **Analytics**: Track clicks (Count, Location, OS).
*   **Custom Aliases**: User can pick `sho.rt/netflix`.

### Non-Functional Requirements
*   **Throughput**: 100M writes/month, 10B reads/month (100:1 ratio).
*   **Latency**: Redirect must happen in < 100ms (p95).
*   **Availability**: 99.99%. If redirect is down, the web is broken.
*   **Durability**: Links should ideally never expire (unless set).

---

## 2. API Design 🔌
Simplicity is key here.

### A. Create Short Link
*   **Endpoint**: `POST /v1/links`
*   **Request**: `{"long_url": "https://google.com", "custom_alias": "my-link"}`
*   **Response**: `{"short_url": "https://sho.rt/Ab3Cd"}`

### B. Redirect (The Core)
*   **Endpoint**: `GET /{short_id}`
*   **Response**: `302 Found` (Header `Location: https://google.com`)

---

## 3. Capacity Planning (Back of the Envelope) 🧮
*   **Write QPS**: ~40 writes/sec (Low).
*   **Read QPS**: ~4,000 reads/sec.
*   **Storage**:
    *   5 Years * 100M links/month * 12 months = 6 Billion links.
    *   500 bytes per object.
    *   Total Storage = 6B * 500B = **3 TB**. (Manageable, fits in one DB).

---

## 3. High-Level Architecture

### Diagram

```mermaid
graph TD
    subgraph "Client"
        User
    end
    
    subgraph "Edge / CDN"
        CDN[("Edge Cache<br/>(Redis)")]
        LB[Load Balancer]
    end
    
    subgraph "Application Plane"
        App["Shortener Service<br/>(Go/Java)"]
        KGS_API["KGS Service<br/>(Issue Keys)"]
        Analytics["Analytics Svc<br/>(Kafka Consumer)"]
    end
    
    subgraph "Offline Plane"
        Worker["KGS Worker<br/>(Background Script)"]
    end
    
    subgraph "Data Plane"
        DB[("Main DB<br/>(NoSQL)")]
        KeyDB[("Unused Keys DB<br/>(Redis Set)")]
        OLAP[("Analytics DB<br/>(ClickHouse)")]
    end
    
    %% Read Flow
    User -->|"1. GET /Ab3Cd"| CDN
    CDN -.->|"Cache Miss"| LB
    LB --> App
    App -->|"2. Read URL"| DB
    App -.->|"3. Async Log"| Analytics
    Analytics -->|"4. Aggregate"| OLAP
    
    %% Write Flow
    User -->|"5. POST /shorten"| LB
    App <-->|"6. Get Key Block"| KGS_API
    KGS_API <--> KeyDB
    App -->|"7. Save"| DB
    
    %% Key Gen Flow
    Worker -->|"8. Pre-Generate Keys"| KeyDB
```

---

## 4. Deep Dive: Key Generation Service (KGS) 🔑
*   **The Problem**: Generating unique keys at runtime.
*   **The Logic**:
    1.  **The Cursor (ZooKeeper/Etcd)**: The Worker maintains a **persistent counter** in a strongly consistent store.
        *   `Current_Max_ID = 10,000,000`.
    2.  **Generation**: Worker reads `Max_ID`, increments it to `10,010,000` (reserves 10k), and generates the Base58 strings for that range.
    3.  **Storage**: Keys are pushed into **Redis Sets** (`SADD unused_keys "abc001"`).
    4.  **Distribution**: App Servers `SPOP` keys from Redis.
*   **What if Redis Dies?** 💥
    *   The "Unused Keys" are lost.
    *   **Recovery**: The Worker wakes up. Checks ZooKeeper. Sees `Max_ID = 10,010,000`.
    *   It starts generating from `10,010,001`.
    *   *Result*: We skipped/lost the previous batch, but **No Collisions**. The system self-heals.

### Base62 vs Base58 (The "I" vs "l" Problem) 🔡
*   **Where is it generated?**: In the **KGS Worker**.
    *   The Worker grabs an integer range (e.g., `1,000,005`).
    *   It runs a function: `String key = Base58.encode(1000005); // returns "234abc"`
    *   It saves "234abc" to Redis. The Database *only* sees the string.
*   **Base58 Composition**:
    *   **Digits (1-9)**: 9 chars (Excludes `0`).
    *   **Uppercase (A-Z)**: 24 chars (Excludes `O`, `I`).
    *   **Lowercase (a-z)**: 25 chars (Excludes `l`).
    *   **Total**: $9 + 24 + 25 = 58$.
*   **Why**: If a user sees `sho.rt/1I0l` on a billboard, they can't type it? Base58 ensures readable strings.

---

## 5. Storage: SQL vs NoSQL? 💾
*   **Data Model**: It is a pure Key-Value mapping.
*   **Schema (Cassandra / DynamoDB)**:
    ```sql
    CREATE TABLE url_map (
        short_id text PRIMARY KEY,  -- "Ab3Cd"
        long_url text,              -- "https://google.com/..."
        user_id text,               -- "u_123" (for "My Links" page)
        created_at timestamp,
        expires_at timestamp
    );
    ```
*   **Scale**: 6 Billion rows.
*   **Decision**: **NoSQL**.
    *   *Pros*: Infinite horizontal scaling. faster Key-Value lookups. Easier to replicate across regions (Multi-Master).
    *   *SQL*: Feasible, but sharding 6B rows is painful.

---

## 6. Deep Dive: Analytics Reliability (Speed vs Accuracy) 📉
*   **User Question**: "If we redirect first, then log to Kafka, what if the log fails?"
*   **The Trade-off**:
    1.  **Block for Kafka**: `Produces -> Wait Ack -> Redirect`. *Safe but Slow*.
    2.  **Fire and Forget**: `Redirect -> Produce (Async)`. *Fast but Risky*.
*   **Decision**: **Fire and Forget**.
    *   Users care about **Speed**. If the redirect takes 500ms because Kafka is slow, they leave.
    *   Losing 0.01% of click stats is acceptable for a generic shortener.
    *   *Contrast*: For the **Ad Click Counter** (Billing), we prioritized Accuracy. Here, we prioritize Latency.

---

## 7. Deep Dive: Low-Latency Redirects (Edge) 🏎️
*   **Goal**: < 100ms worldwide.
*   **Problem**: DB is in `us-east-1`. User is in `Tokyo`. Speed of light = 150ms round trip.
*   **Solution**: **Geo-Distributed Caching**.
    *   **Cache Strategy**: `Write-Through` or `Cache-Aside` with high TTL.
    *   **Geo-Replication**: Deploy Read Replicas (Redis) in `EU`, `ASIA`, `US`.
    *   **Use 302 vs 301**:
        *   **301 (Permanent)**: Browser caches redirect. *Zero* latency, but **No Analytics**.
        *   **302 (Temporary)**: Browser asks server every time. **Analytics** works, but higher load.
        *   *Decision*: Use 302 (we need to track clicks).

---

## 8. Deep Dive: Abuse Prevention 🛡️
*   **Problem**: Phishers use TinyURL to mask malicious links.
*   **Solution**:
    1.  **Rate Limiting**: IP limit.
    2.  **Bloom Filters**: Check `long_url` against Google Safe Browsing blacklist.
    3.  **Honeypots**: Hidden form fields for bots.
