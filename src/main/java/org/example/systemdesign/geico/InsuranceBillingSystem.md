# System Design: Insurance Billing Platform 🧾💰

**Level**: Principal Engineer / Engineering Manager
**Scope**: Design the financial heart of Geico – handling Invoicing, Proration, Payments, Delinquency, and Reconciliation for millions of policies.

---

## 1. Requirements & Constraints 📉

### 1.1 The "Insurance Billing" Differences
*   **Proration**: Users change cars mid-month. We must calculate the *exact* daily difference.
*   **Equity Date**: Insurance is "Pre-paid". If you stop paying, we don't cancel you *today*. We cancel you when your "Account Equity" runs out (plus state-mandated notice periods).
*   **Reinstatement**: Users pay 5 days late (after Cancellation). We must "Resurrect" the policy gaps.

### 1.2 Functional Requirements
*   **Invoicing**: Generate bills (Monthly, Semi-Annual, Paid-in-Full).
*   **Payments**: Accept CC/ACH. Support Auto-Pay.
*   **Lifecycle**: Manage transitions: `Active` -> `Grace Period` -> `Cancelled_NonPay` -> `Reinstated`.
*   **Ledger**: Immutable record of every cent (Double-Entry).

### 1.3 Non-Functional Requirements
*   **Correctness**: 0.00% error tolerance.
*   **Idempotency**: Never charge a user twice.
*   **Compliance**: Send "Notice of Cancellation" (NOC) letters exactly 15 days before cancellation (State Regulated).

---

## 2. Architecture: The Financial State Machine 🏛️

This is not a CRUD app. It is a **State Machine Driver**.

```mermaid
graph TD
    subgraph "Core Billing Domain"
        PolicyEngine["Policy System"] -->|"1. Start Reinstatement Saga"| Orchestrator["Saga Orchestrator"]
        
        Orchestrator -->|"2. Calc Proration"| Calculator
        Orchestrator -->|"3. Execute Local Tx"| BillingEngine
        
        BillingEngine -->|"4. Atomic Write"| LedgerDB[("Ledger + Outbox Table")]
        BillingEngine -->|"5. Generate Invoice"| InvoiceSvc
    end

    subgraph "Event Reliability (Outbox Pattern)"
        LedgerDB -.->|"6. CDC Log Miner"| Relay["Debezium Relay"]
        Relay -->|"7. Pub: PaymentSuccess"| Kafka["Kafka Bus"]
        
        Kafka -->|"8. Reactivate"| DownstreamPolicy["Policy Service"]
        Kafka -->|"9. Push Notif"| DownstreamApp["Mobile App"]
        Kafka -->|"10. Analytics"| DownstreamLake["Data Lake (Snowflake)"]
    end

    subgraph "Payment Processing"
        PGw[Payment Gateway] -->|"8. Webhook"| PaymentSvc
        PaymentSvc -->|"9. Notify Saga"| Orchestrator
    end

    subgraph "Dunning & Lifecycle (The Cron)"
        Cron["Master Cron (2 AM)"] -->|"10. Partition & Push"| JobQueue[("Job Queue (SQS)")]
        JobQueue -->|"11. Fetch Task"| Worker[Lifecycle Worker]
        
        Worker -->|"12. Query State"| BillingEngine
        Worker -->|"13. Trigger NOC"| PrintingSvc["Print Service"]
        Worker -.->|"13b. Cancel Context"| Kafka
    end

    subgraph "Observability & Audit"
        ReconBot["Reconciliation Bot (1%)"] -.->|"14. Audit Balance"| LedgerDB
        ReconBot -.->|"15. Verify State"| BillingEngine
        ReconBot -->|"16. Alert Mismatch (P0)"| PagerDuty
    end
```

---

## 3. Deep Dive: The Billing State Machine (Finite State Machine) 🚦

The status of a policy isn't just "Active" or "Cancelled".

### 3.1 The States
1.  **Active**: Paid up. Equity > 0.
2.  **Delinquent (Grace Period)**: Invoice Due Date passed.
    *   *Action*: Trigger "Notice of Intent to Cancel" (NOC).
    *   *Constraint*: Coverage is still active (State Law).
3.  **Pending Cancellation**: NOC period (e.g., 15 days) expired.
    *   *Action*: Send "Final Cancellation" to Policy System.
4.  **Terminated**: Coverage ended.
5.  **Reinstated (with Lapse)**: User paid 5 days late. Coverage restored, but with a 5-day "Lapse" (Uninsured period).
6.  **Reinstated (Rescind)**: User paid *during* Grace Period. Cancellation "Rescinded".

### 3.2 Handling "Race Conditions" in State
*   *Scenario*: User pays on Day 15 (5:00 PM). System runs Cancellation Job on Day 15 (5:01 PM).
*   **Locking**: The `ApplyPayment` transaction acts on the **Aggregate Root** (Billing Account). It must acquire a row lock or optimistic lock version check.
*   **Outcome**: If Payment succeeds, the State transitions back to `Active`. The Cancellation Job sees `Active` and does nothing.

### 3.3 Deep Dive: The Daily Lifecycle Job (The Heartbeat) 💓
This is not a simple SQL Update. It requires a **Distributed Map-Reduce** approach to handle 10M policies.

1.  **Partitioning (The "Map" Step)**:
    *   The Master Cron wakes up at 2:00 AM (Low traffic).
    *   It splits the `billing_accounts` table by ID range (e.g., `00-FF`).
    *   It pushes 256 "Partition Tasks" to an SQS Queue.
2.  **Worker Execution (The "Reduce" Step)**:
    *   Workers pick up a range (e.g., Accounts ending in `0A`).
    *   **Query**: `SELECT * FROM accounts WHERE partition='0A' AND next_action_date <= TODAY`.
    *   **Logic**:
        *   If `Active` and `Equity < 0` -> Transition to `Delinquent`.
        *   If `Delinquent` and `Time > 15 Days` -> Transition to `Cancelled`.
3.  **Side Effects**:
    *   If Cancellation triggered, emit `Send_NOC_Letter_Event`.
    *   The Print Vendor Service consumes this and mails the physical letter (Compliance Requirement).

### 3.4 Alternative: Precise Scheduling (Delay Queues) ⏱️
"Is Cron the best way? It creates a massive spike of work at 2 AM."

*   **The Alternative**: **Per-User Delay Queue**.
    *   When Invoice Generated (Jan 1): Push message `Check_Payment` to SQS with **Delay = 15 Days**.
    *   Jan 16: Message becomes visible. Worker processes *just this one user*.
*   **Trade-off**:
    *   **Pros**: Smooth load. Work spreads out evenly across the day.
    *   **Cons (The "Ghost" Problem)**: If User pays on Jan 10, the message *is still in the queue*.
    *   **Solution**: **Read-Repair**. When the worker wakes up on Jan 16, it **MUST** query the DB: *"Is this user actually still unpaid?"*. If they paid, discard the message.

### 3.5 The Verdict & Principal Patterns 🛡️

**Recommendation**: Use **Option 3.3 (Partitioned Cron)**.
*   *Why?* **Safety First**. In Billing, "Missing a Cancellation" (giving free coverage) is bad, but "Accidentally Cancelling" (lawsuit) is worse.
*   **Self-Healing**: A Cron query `WHERE next_action <= TODAY` automatically catches up if the system was down yesterday. A Delay Queue would require complex "Re-drive" logic for missed messages.

**Ensuring Traceability & Accuracy**:
1.  **Traceability (The "Why"):**
    *   Every Ledger Entry must have a `correlation_id`.
    *   *Bad*: `Reason: "Cancelled"`
    *   *Good*: `Reason: "Cancelled_NonPay", Job_ID: "cron_2024_02_05", Trigger_Rule: "15_Day_NOC_Expired"`
2.  **Observability (The "Pulse"):**
    *   **Metric**: `cancellation_job.lag_seconds`. (Are we processing Day 15 cancellations on Day 16?).
    *   **Alert**: `payment_received_after_cancellation_count > 0`. (Did a race condition occur?).
3.  **Accuracy (The "Double Check"):**
    *   **Reconciliation Bot**: An independent process that runs on a random 1% sample daily.
    *   *Logic*: "Sum(Ledger) == Balance?" AND "If Status=Active, is Equity > 0?".
    *   If mismatch -> **P0 Page**.

---

## 4. Deep Dive: The Double-Entry Ledger 📒

Never use `UPDATE balance = balance - 50`. **Auditability is dead if you do.**

### 4.1 The Schema
Every financial movement is a pair of entries (Debit/Credit) that sum to zero.

```sql
CREATE TABLE ledger_entries (
    transaction_id uuid,
    account_id uuid, -- "User:123" or "Revenue:GL_400"
    type varchar,    -- DEBIT / CREDIT
    amount decimal(19, 4),
    
    -- Context
    reason_code varchar, -- "INVOICE_GENERATED", "PAYMENT_RECEIVED"
    related_entity_id varchar -- "Invoice #55"
);
```

### 4.2 Example: Generating a Bill ($100)
1.  **Debit**: `User_Receivable` (+$100) -> *User owes us money*.
2.  **Credit**: `Unearned_Premium` (+$100) -> *We have liability to provide coverage*.

### 4.3 Example: User Pays ($100)
1.  **Debit**: `Cash_Account` (+$100) -> *Money in bank*.
2.  **Credit**: `User_Receivable` (-$100) -> *User debt cleared*.

---

## 5. Deep Dive: Proration Logic (The Math) ➗

User adds a car on **Jan 15**. Policy ends **Jan 31**. Monthly Premium increases by $60/mo.

### 5.1 The Algorithm
1.  **Calculate Per Diem**: $60 / 30 days = $2.00/day.
2.  **Calculate Remaining Days**: Jan 15 to Jan 31 = 16 days (Inclusive? Check state laws).
3.  **Calculate Prorated Amount**: $2.00 * 16 = $32.00.
4.  **Invoicing Strategy**:
    *   *Immediate Bill*: Charge $32 now.
    *   *Spread*: Add $32 to the *next* bill (if < Threshold).
    *   **Decision**: Geico usually spreads small amounts, bills large ones ($> $20).

---

## 6. Principal Extension: Equity-Based Billing ⚖️

Instead of "Due Dates", we track "Paid-To Date".

### 6.1 The "Paid-To" Date
*   Formula: `Paid_To = Last_Paid_Date + (Cash_Balance / Daily_Rate)`.
*   *Example*:
    *   Cash Balance: $50.
    *   Daily Rate: $5/day.
    *   Paid To: Today + 10 Days.
*   **Advantage**: Handles proration naturally. If user adds a car, `Daily_Rate` goes up to $10/day. `Paid_To` drops to "Today + 5 Days".
*   **Logic**: If `Paid_To < (Today + Required_Notice_Period)`, trigger Cancellation Workflow.

---

## 7. Deep Dive: Distributed Consistency Patterns 🤖

Financial systems cannot blindly "fire and forget".

### 7.1 Deep Dive: Why Outbox? (The Dual Write Problem) 💀
*   **The Requirement (Why 2 writes?)**:
    1.  **Write 1 (Storage)**: Update Postgres so Billing knows "Balance = $0".
    2.  **Write 2 (Notification)**: Tell Policy Service to "Re-activate".
*   **Why not just read Postgres? (The Shared Database Anti-Pattern)**:
    *   **Coupling**: If Policy Service reads `billing_db`, any schema change (e.g., renaming `amount` to `value`) breaks the Policy Service.
    *   **Logic Leak**: "Paid" isn't just `balance == 0`. It's `balance == 0 AND status != FRAUD`. If Policy Service queries the DB directly, it might miss this logic. Billing must own its own truth.
    *   **Scale**: 10M users. If Policy Service polls the DB every second, the DB dies.
*   **The Problem**:
    *   **Scenario**: You want to (A) Update SQL and (B) Publish to Kafka.
*   **The Naive Code**:
    ```java
    db.commit(ledgerEntry); // SUCCESS
    // ... Network Blip ...
    kafka.send(paymentEvent); // FAIL!
    ```
*   **The Result**: INCONSISTENCY. The User has paid (DB says yes), but the "Unlock Account" Service never heard about it (Kafka says nothing).
*   **The Solution**: **Transactional Outbox**.
    1.  **Atomic Commit**: We insert the event into a hidden `outbox` SQL table *in the same transaction* as the Ledger. Either both happen, or neither.
    2.  **Async Relay**: A background process (Debezium) reads the `outbox` table and safely pushes to Kafka, retrying until success.

### 7.2 The Reinstatement Saga (Orchestration)
*   User pays to Reinstate a cancelled policy.
*   **Steps**:
    1.  **Billing**: Charge Credit Card (Success).
    2.  **Billing**: Update Ledger (Success).
    3.  **Policy Svc**: `ResurrectPolicy()` -> **FAILS** (e.g., "Too many accidents").
*   **The Saga (Compensation)**:
    *   The Billing Orchestrator catches the error.
    *   It triggers `Compensating Transaction`: **Refund the Payment**.
    *   It updates Ledger: `REVERSAL` transaction.
    *   It sends email: "Reinstatement declined, money refunded."

---

## 8. Core API Definitions 💻

### 7.1 Invoice Generation API
```protobuf
service BillingService {
    // Called by Cron or Policy Event
    rpc GenerateInvoice(InvoiceRequest) returns (Invoice);
    
    // Called by Payment Gateway Webhook
    rpc RecordPayment(PaymentEvent) returns (Ack);
}

message InvoiceRequest {
    string policy_id = 1;
    Date target_date = 2; // "Bill for February"
}
```

### 7.2 Idempotency Keys (Critical)
*   Payments often timeout. Webhooks retry.
*   We use a distinctive `idempotency_key` (e.g., `stripe_charge_id`).
*   **Logic**:
    1.  Check `payment_log` table for `stripe_charge_id`.
    2.  If exists, return `Success` (Do nothing).
    3.  If new, execute Ledger Transaction.

---

## 8. Summary for the Interview
1.  **State Machine**: "I verified the transitions between Grace Period and Cancellation to prevent illegal cancellations."
2.  **Ledger**: "I used Double-Entry accounting to ensure every dollar is tracked and auditable."
3.  **Equity**: "I moved from 'DueDate' logic to 'PaidToDate' logic to handle messy mid-term endorsements cleanly."
