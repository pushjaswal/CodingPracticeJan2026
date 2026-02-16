# System Design: Retroactive Policy Engine (Event Replay) ⏪

**Level**: Principal Engineer / Staff+
**Scope**: Design the "Adjustment Engine" that handles Out-of-Order events (e.g., "I bought this policy last week") and Regulatory Mass Refunds.

---

## 1. Requirements & Constraints 📉

### 1.1 The Business Problem
*   **Backdated Purchase**: User buys Policy on Feb 5, but sets `effective_date = Jan 1`.
    *   *Challenge*: Any accidents between Jan 1 - Feb 5 were previously "Uninsured". Now they are "Insured". We must re-process them.
*   **Regulatory Refund (Mass)**: Govt mandates: "Refund 15% of premiums for Sept 2025 due to Hurricane".
    *   *Challenge*: We must modify 10M past invoices without breaking accounting immutability.

### 1.2 Functional Requirements
*   **State Reconstruction**: `GetBalance(User, Time=T)` must reflect all retroactive changes known *now*.
*   **Trigger Chaining**: A retroactive policy change must automatically trigger a "Claims Re-evaluation".
*   **Audit Trail**: We must explain *why* a balance changed. "It changed because on Feb 5 we received a Backdated Event."

---

## 2. Architecture: Kappa Architecture (Stream Replay) 🌊

We treat State as a function of the Event Log. `State(t) = Apply(Events 0...t)`.

```mermaid
graph TD
    subgraph "Input Stream"
        UserAction[User Action] -->|"1. Buy Policy (Eff: Jan 1)"| Ingest
        Regulator[Govt Mandate] -->|"1. Mass Refund (Eff: Sept 1)"| Ingest
    end

    subgraph "The Log (Immutable)"
        Ingest -->|"2. Append"| EventLog[("Event Log (Kafka/Pulsar)")]
    end
    
    subgraph "The Retroactive Engine"
        EventLog -->|"stream"| Router{Type?}
        
        Router -->|"Standard"| StateUpdater[State Updater]
        Router -->|"Retroactive"| ReplayEngine[Replay Engine]
        
        ReplayEngine -->|"3. Fetch Old Snapshot"| SnapshotDB[("Snapshot DB")]
        ReplayEngine -->|"4. Re-Apply Events"| ReplayEngine
        
        ReplayEngine -->|"5. Generate Adjustment"| AdjustmentStream[Adjustment Topic]
    end

    subgraph "Downstream"
        AdjustmentStream -->|"6. Recalculate Bill"| BillingService
        AdjustmentStream -->|"6. Re-open Claim"| ClaimsService
    end
```

---

## 3. Deep Dive: The Replay Algorithm 🔄

How do we handle a "Insert into the past" without rewriting the log?

### 3.1 The Scenario
1.  **Jan 1**: `Bill_Created($100)` -> Balance: $100.
2.  **Jan 15**: `Payment_Received($100)` -> Balance: $0.
3.  **Feb 1 (Today)**: `Retro_Discount($20)` effective **Jan 1**.

### 3.2 The Logic (Out-of-Order Handling)
We do **not** change the Jan 1 Bill. We issue a **Correction**.
1.  **Detect**: Event Effective Date (`Jan 1`) < Current High Watermark (`Feb 1`).
2.  **Rewind**: Load State Snapshot from `Jan 1` (Balance $0).
3.  **Inject**: Apply `Discount($20)`. New Balance: -$20.
4.  **Replay**: Re-apply subsequent events (`Payment($100)`).
5.  **Diff**: Compare New State (`-$20`) with Old Current State (`$0`).
6.  **Emit**: Generate `Adjustment_Credit($20)`.

### 3.3 Mass updates (The "Thundering Herd")
*   **Problem**: Updating 10M users at once kills the DB.
*   **Solution**: **Partitioned Rollout**.
    *   The "Govt Mandate" event is 1 event.
    *   A **Shard Processor** expands this 1 event into 10M `UserCommand` events, fed into Kafka partition by partition over 48 hours.

---

## 4. Deep Dive: Dependency Graph (Chained Reactions) 🔗

Changing a Policy isn't just about Billing. It affects Claims.

*   **Graph**: `Policy` -> `Coverage` -> `Claim`.
*   **Scenario**:
    *   Claim #123 rejected on Jan 10 because "No Coverage".
    *   Feb 1: Policy Backdated to Jan 1. Coverage exists!
*   **Reactive Flow**:
    1.  Policy Service emits `Coverage_Window_Changed(User, Start=Jan 1)`.
    2.  Claims Service listens. Queries: "Did I reject any claims for this user after Jan 1?".
    3.  Found Claim #123.
    4.  **Action**: Auto-Reopen Claim.

---

## 5. Core API & Data Models 💻

### 5.1 The Command API
```protobuf
message ModifyPolicyCommand {
    string policy_id = 1;
    EventType type = 2; // ADD_DRIVER, CHANGE_ADDRESS
    
    // The Critical Field
    int64 effective_timestamp = 3; // "When does this apply?"
    
    // Audit
    string reason = 4; // "User correction", "Govt Mandate #99"
}
```

### 5.2 The Adjustment Event (Output)
```json
{
  "type": "BALANCE_ADJUSTMENT",
  "user_id": "u_123",
  "amount": -20.00,
  "currency": "USD",
  "related_event_id": "evt_retro_99",
  "explanation": "Retroactive discount applied from Jan 1"
}
```

---

## 6. Principal Extension: Bitemporal Windows (Window Joins) 🧠

Processing retro-events requires joining streams across time.

*   **Metric**: "Average Speed during Trip".
*   **Correction**: "Trip Start Time" corrected from 10:00 to 09:55.
*   **Streaming Join**:
    *   We need to join `GPS_Stream` with `Trip_Window`.
    *   If `Trip_Window` moves back, we must **retract** the old aggregation and emit a new one including the 09:55-10:00 data points.
    *   **Flink SQL**: `SELECT avg(speed) FROM gps MATCH_RECOGNIZE (...)` handles retractions automatically if properly configured.

---

## 7. Summary for the Interview
1.  **Immutability**: "We handles retroactive changes by adding *new* correction events, never by modifying the past."
2.  **Side Effects**: "I designed a Chained Reaction system so a Policy change auto-corrects Claims and Billing."
3.  **Scale**: "For mass government mandates, I use a Map-Reduce style expansion to throttle the load."
