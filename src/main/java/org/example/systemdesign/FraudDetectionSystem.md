# System Design: Real-Time Fraud Detection System 🕵️‍♂️

**Level**: Principal Engineer / Staff+
**Scope**: Design a system to block fraudulent payments in real-time (< 200ms) without blocking legitimate 
users.

---

## 1. Requirements & Constraints 📉

### 1.1 The "Precision/Recall" Trade-off
*   **False Negative (Fraud gets through)**: We lose money (Chargeback).
*   **False Positive (Good user blocked)**: We lose trust (User leaves forever).
*   **Constraint**: False Positives are arguably *worse* than False Negatives in growth phase.
*   **Latency**: The payment gateway waits **max 300ms**. If we timeout, we must "Default Allow" or "Default Deny" (Business decision).

### 1.2 Scale
*   **Throughput**: 10,000 TPS (Transactions Per Second).
*   **Data Velocity**: Streaming features (User clicked 5 times in 1 second).

---

## 2. Architecture: The Defense in Depth 🏰

We use a "Swiss Cheese" model. No single layer catches everything.

```mermaid
graph TD
    subgraph "Checkout Flow"
        User[User] -->|"1. Pay $50"| API[Payment Gateway]
    end

    subgraph "Fraud Service (Synchronous < 200ms)"
        API -->|"2. Eval Request"| Orchestrator
        
        Orchestrator -->|"3. Get Features"| FeatureStore[("Feature Store (Redis)")];
        
        Orchestrator -->|"4. Check Rules"| Rules["Rule Engine (Drools/EasyRules)"]
        Orchestrator -->|"5. Check ML"| ML["ML Model Serving (XGBoost)"]
        
        Rules -->|"Score"| Decider
        ML -->|"Prob = 0.85"| Decider
        
        Decider -->|"6. DECISION (Block/Allow/Challenge)"| API
    end

    subgraph "Async Analysis (Post-Auth)"
        API -.->|"7. Pub/Sub"| Kafka
        Kafka --> Graph["Graph DB (Neo4j) - Ring Detection"]
        Kafka --> Human["Case Management (Human Review)"]
    end
```

### 2.1 The Decision Logic
The **Orchestrator** gathers signals and makes a final call.
1.  **Block List**: Is IP in `bad_ips`? -> **BLOCK** (Fast fail).
2.  **Rules**: "Txn > $10,000 and New Device?" -> **CHALLENGE (2FA)**.
3.  **ML Model**: "Probability this is fraud = 0.92" -> **BLOCK**.

---

## 3. Deep Dive: The Feature Store (Velocity Checks) 🏎️

The raw transaction (`amount=50`) means nothing. We need **Context**.

### 3.1 Streaming Aggregation (Sliding Windows)
*   **Question**: "Has this user spent > $500 in the last hour?"
*   **Naive Approach**: `SELECT sum(amt) FROM txns WHERE user=X AND time > now()-1h`.
    *   *Result*: Too slow (SQL Scan). Kills latency.
*   **Principal Solution**: **Redis Time-Series / Sliding Window**.
    *   Store a list of buckets: `[10:00: $50, 10:05: $20, ...]`.
    *   Increment the current bucket in O(1).
    *   Sum buckets in O(1).

### 3.2 The Feature Vector
The ML model needs a flattened vector:
```json
{
  "amt": 50.00,
  "velocity_1h_count": 12,    // From Feature Store
  "velocity_24h_sum": 500.00, // From Feature Store
  "distance_from_last_ip": 5000_km, // Calculated
  "device_fingerprint_age": 2_days
}
```

---

## 4. Deep Dive: Machine Learning Pipeline 🧠

### 4.1 Training vs Serving Skew
*   **Problem**: Data Scientist trains on SQL data ("Yesterday's Velocity"). Engineer implements Redis data ("Right Now's Velocity").
*   **Discrepancy**: The logic diverts. Model performs worse in production.
*   **Solution**: **Unified Feature Store (Feast/Tecton)**.
    *   Define feature logic *once* (e.g., PySpark).
    *   System materializes it to **Redis** (for Online Serving).
    *   System materializes it to **Parquet** (for Offline Training).

### 4.2 Shadow Mode (The Canary)
Never deploy a blocking model to 100% immediately.
1.  Deploy Model V2 in **Shadow Mode**.
2.  It receives live traffic and logs predictions but **does not block**.
3.  We compare V2 predictions against "Ground Truth" (Chargebacks received 30 days later) to verify precision.

---

## 5. Deep Dive: Graph Analysis (Ring Detection) 💍

Sophisticated rings share attributes.
*   *Account A* and *Account B* have different emails but the same **Device ID**.
*   *Account C* shares a **Credit Card** with *Account B*.

### 5.1 Graph Query (Neo4j/TigerGraph)
Async check (Post-Auth) to shut down rings.
```cypher
MATCH (u:User)-[:USED]->(d:Device)<-[:USED]-(u2:User)
WHERE u.id = 'current_user' AND count(u2) > 5
RETURN "Device used by > 5 users"
```
*   **Action**: If detecting a ring, ban *all* nodes in the cluster effectively immediately.

---

## 6. Core API & Data Models 💻

### 6.1 Evaluation API
```protobuf
service FraudEvaluator {
  rpc EvaluateTxn(TxnContext) returns (Decision);
}

message TxnContext {
  string user_id = 1;
  double amount = 2;
  string currency = 3;
  string ip_address = 4;
  DeviceFingerprint device = 5;
}

message Decision {
  enum Action { ALLOW, BLOCK, CHALLENGE }
  Action action = 1;
  string reason_code = 2; // "RULE_VELOCITY_HIGH"
  double risk_score = 3;  // 0.0 to 1.0
}
```

### 6.2 Redis Schema (Velocity Features)
Using `HLL` (HyperLogLog) for distinct counts to save memory.
```bash
# Key: vel:{user_id}:1h
# Score: Timestamp
ZADD vel:user_123:1h 1670000000 "txn_id_A"
ZREMRESULT rangebyscore vel:user_123:1h 0 (now - 1h) # Evict old
ZCARD vel:user_123:1h # Get Count
```

---

## 7. Principal Extension: "The Human Element" 👮‍♀️

### 7.1 Case Management Queue
Models aren't perfect. We need human reviewers for "Grey Area" (Score 0.7 - 0.9).
*   **Priority Queue**: Sort cases by `Potential_Loss` ($$$).
*   **Tooling**: Show the analyst the "Graph" (Who else is connected?).
*   **Feedback Loop**: When Analyst marks "False Positive", this label goes back into the ML Training Set immediately (Active Learning).

---

## 8. Summary for the Interview
1.  **Latency**: "I used Redis for features because SQL is too slow for the 200ms budget."
2.  **Immutability**: "Rules are deterministic; ML is probabilistic. We need both."
3.  **Graph**: "Tabular data misses Rings. Graph DB catches linked entities."
