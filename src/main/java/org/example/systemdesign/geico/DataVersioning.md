# System Design: Distributed Data Versioning (The "Time Machine") ⏳

**Level**: Principal Engineer / Staff+
**Scope**: Design a system that allows us to query the state of *any* entity (Policy, Trip Score, User Profile) at *any* point in time, handling out-of-order updates and changing algorithms.

---

## 1. Requirements & Constraints 📉

### 1.1 The "Telematics" Problem
*   **Scenario**:
    *   **Day 1**: User drives. We calculate Score = 80 (Good).
    *   **Day 2**: We deploy a better map algorithm. It realizes the user was actually speeding in a school zone. Recalculated Score = 60 (Bad).
*   **Constraint**: We must keep *both* versions.
    *   **Version 1 (80)**: Used for the bill we *already sent*.
    *   **Version 2 (60)**: Used for future risk modeling.

### 1.2 Functional Requirements
*   **Time Travel**: Query `GetPolicy(id, time=2023-01-01)`.
*   **Immutability**: Never overwrite data (`UPDATE` is forbidden). Only `INSERT`.
*   **Conflict Resolution**: Handle concurrent updates from distributed nodes.

### 1.3 Non-Functional Requirements
*   **Throughput**: High Write Volume (Every sensor reading updates state).
*   **Storage Efficiency**: Cannot store a full snapshots for every millisec. Use Delta Compression.

---

## 2. Architecture: Event Sourcing & CQRS 🏛️

We separate **Writes** (The Log) from **Reads** (The Views).

```mermaid
graph TD
    subgraph "Write Side (Command)"
        Client -->|"1. Update Policy"| CommandAPI
        CommandAPI -->|"2. Append Event"| EventLog[("Event Store (Kafka/Pulsar)")]
    end

    subgraph "The Time Machine (Processing)"
        EventLog -->|"stream"| StateBuilder[Flink State Builder]
        
        StateBuilder -->|"3. Materialize Version"| VersionDB[("Bi-Temporal DB (Postgres/HBase)")]
    end

    subgraph "Read Side (Query)"
        Analyst -->|"4. 'Show me Policy state as of Tues'"| QueryAPI
        QueryAPI --> VersionDB
    end
```

---

## 3. Deep Dive: Bi-Temporal Data Modeling 🕰️

Standard databases only track "Now". For Insurance/Finance, we need **Two Time Dimensions**.

### 3.1 The Two Clocks
1.  **Valid Time (Event Time)**: When did the driving *actually happen*? (Real World).
2.  **Transaction Time (Processing Time)**: When did our system *record* it? (System World).

### 3.2 The Example
*   **Fact**: Accident happened on `Jan 1st` (Valid Time).
*   **Report**: User reported it on `Jan 5th` (Transaction Time).
*   **Correction**: User updated details on `Jan 6th` (Transaction Time).

### 3.3 The Schema (Slowly Changing Dimensions Type 2)
We don't just store `state`. We store validity intervals.

```sql
CREATE TABLE policy_versions (
    policy_id uuid,
    
    -- When does this version apply in the Real World?
    valid_from timestamp,
    valid_to timestamp,
    
    -- When did the System know about this?
    system_from timestamp,
    system_to timestamp,
    
    -- Data
    risk_score int,
    premium_amount decimal,
    
    PRIMARY KEY (policy_id, valid_from, system_from)
);
```
*   **Query**: `SELECT * WHERE valid_time BETWEEN valid_from/to AND system_time BETWEEN system_from/to`.

---

## 4. Deep Dive: Conflict Resolution (Vector Clocks) ⚔️

In a distributed system, two servers might update the same Trip Score simultaneously.

### 4.1 Last Write Wins (LWW) - The Naive Way
*   Use `SystemWallClock`.
*   **Flaw**: Clocks drift. If Server A is 5ms ahead of Server B, A overwrites B unfairly.

### 4.2 Vector Clocks (Principal Way)
*   **Mechanism**: We track "Logic Time" per node. `[NodeA: 1, NodeB: 2]`.
*   **Scenario**:
    *   Version X: `[A:1, B:1]`
    *   Update Y comes from A: `[A:2, B:1]` -> **Descendant**. (Auto-Merge).
    *   Update Z comes from B: `[A:1, B:2]` -> **Conflict!** (Parallel to Update Y).
*   **Resolution**:
    *   For Telematics, we typically force a **Re-Merge** (Recalculate score using inputs from both A and B).

---

## 5. Deep Dive: Storage Optimization (Delta Chains) 💾

Storing full rows for every version allows Time Travel, but costs Petabytes.

### 5.1 The "Snapshot + Delta" Pattern
*   **Snapshot**: Store full state on `Sunday @ 12:00`.
*   **Deltas**: Store only changes (`diff`) for Mon-Sat.
*   **Read Logic**:
    *   To read `Wednesday`: Load `Sunday Snapshot` + Apply `Mon, Tue, Wed Deltas`.
*   **Compaction**: Every week, the "Deltas" are merged into a new Snapshot (in the background) to keep read latency low.

---

## 6. Core API & Data Models 💻

### 6.1 The "Time Travel" API
```protobuf
service StateStore {
    // Standard Query (Latest)
    rpc GetPolicy(GetRequest) returns (PolicyState);
    
    // Time Travel Query
    rpc GetPolicyAsOf(TimeTravelRequest) returns (PolicyState);
}

message TimeTravelRequest {
    string policy_id = 1;
    
    // The "Two Clocks"
    int64 valid_time = 2;   // "State of the car at 5:00 PM"
    int64 system_time = 3;  // "As we knew it on Tuesday"
}
```

### 6.2 The Event Envelope (Kafka)
```json
{
  "event_id": "evt_9988",
  "type": "TRIP_SCORED",
  "entity_id": "trip_abc",
  "payload": { "score": 85 },
  "metadata": {
    "schema_version": 2,
    "algorithm_version": "v3.1", // Critical: Knowing WHICH algo calculated this
    "occurred_at": 1670000000,
    "processed_at": 1670000005
  }
}
```

---

## 7. Principal Extension: Schema Evolution Strategy 🧬

What happens when we upgrade from `Score (Int)` to `Score (Float)`?

### 7.1 The Schema Registry (Protobuf/Avro)
*   **Rule**: Changes must be **Forward Compatible**.
    *   You can add fields.
    *   You cannot rename/delete required fields.
*   **Pipeline**: The Flink processors fetch the Schema ID (`#105`) from the Registry. If they see a new ID, they dynamically load the deserializer. Consumers that don't know the new field just ignore it (Forward Compatibility).

---

## 8. Summary for the Interview
1.  **Bi-Temporal is Key**: "For insurance, 'When it happened' and 'When we knew it' are different. I designed for both."
2.  **Immutability**: "I never use UPDATE. I treats calls as an infinite log of facts."
3.  **Traceability**: "By tagging every row with `algorithm_version`, we can answer Audit questions ('Why was my premium high?') perfectly."
