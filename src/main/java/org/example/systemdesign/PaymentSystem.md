# System Design Interview Guide: Payment System (Stripe-like)

This guide covers the design of a **Global Payment Gateway** (like Stripe, PayPal, or internal billing systems).
This is the ultimate "Correctness over Scalability" question. "Move fast and break things" does *not* apply to money.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Pay(amount, currency, source)**: Process a payment from a user.
*   **流程 (Flow)**: Support the Two-Phase Commit of payments: **Authorize** (Hold funds) -> **Capture** (Settle funds).
*   **External Integration**: Must talk to Banks/Card Networks (Visa/Mastercard) via "PSPs" (Payment Service Providers).
*   **Reconciliation**: Daily batch process to ensure our DB matches the Bank's DB.

### Non-Functional Requirements
*   **Zero Data Loss**: ACID compliance is non-negotiable.
*   **Idempotency**: Clicking "Pay" twice must never charge the user twice.
*   **Consistency**: Strong Consistency.
*   **Throughput**: 10,000 TPS (High, but handling locking is the bottleneck).

---

## 2. The Core Design Decision: SQL vs. NoSQL
*   **NoSQL (Cassandra/DynamoDB)**:
    *   *Pros*: Infinite scaling.
    *   *Cons*: Eventual consistency. "Reading your own write" might fail. No cross-row transactions.
    *   *Verdict*: **NEVER use NoSQL for the Core Ledger**.
*   **SQL (PostgreSQL/MySQL - The Winner)**:
    *   *Pros*: **ACID Transactions**. Row-level locking. Foreign Keys ensure integrity.
    *   *Scaling*: Use **Sharding** (by MerchantID or UserID) to handle 10k TPS.

---

## 3. High-Level API Design

### The Idempotency Key 🔑
Every API call *must* include a client-generated UUID `Idempotency-Key` header.

```http
POST /v1/charges
Idempotency-Key: "uuid-gen-by-client-retry-3"
Body: {
  "amount": 1000,
  "currency": "USD",
  "source": "tok_visa"
}
```

**Server Logic**:
1.  Check Redis/DB: "Have I seen key `uuid...`?"
2.  If Yes: Return the *previous cached response*. Do not execute logic.
3.  If No: Lock row -> Execute Logic -> Save Response -> Return.

---

## 4. Data Model: The Double-Entry Ledger 📒

Don't just store `balance = 100`. Store the *movements* of money.
Equation: `Sum(Debits) == Sum(Credits)` always.

### Core Entities
1.  **Payment**: `status` (Created, Authorized, Captured, Failed).
2.  **LedgerEntry**:
    *   `id`, `transaction_id`
    *   `account` (e.g., "UserWallet", "MerchantBalance", "SystemReserve")
    *   `amount` (Credit is +, Debit is -)

### Example Transaction (Authorization)
User buys a $10 item. We don't move money to Merchant yet; we hold it.
| Account | Debit/Credit | Amount |
| :--- | :--- | :--- |
| **User_Visa_Card** | Debit (-) | -$10 |
| **System_Pending_Reserve** | Credit (+) | +$10 |
*(Sum = 0)*

---

## 5. Architecture Diagram

```mermaid
graph TD
    subgraph "External World"
        Client
        Bank["External PSP (Chase/Stripe)"]
    end

    subgraph "Payment Platform"
        LB[Load Balancer]
        API[Payment Service]
        
        subgraph "Data Plane"
            DB[("Sharded SQL DB")]
            Redis[("Redis - Idempotency")]
            Outbox[("Outbox Table")]
        end
        
        subgraph "Async Tier"
            Poller[("CDC / Outbox Poller")]
            Queue[("Payment Event Queue")]
            DLQ[("Dead Letter Queue")]
            PSPWorker[PSP Connector Worker]
            Reconciler[Daily Reconciliation Batch]
        end
    end
    
    Client -->|"1. POST /charge"| LB
    LB --> API
    
    API <-->|"2. Check Locks"| Redis
    API -->|"3. TRANSACTION: Insert Payment + Insert Outbox"| DB
    DB -.->|"Atomic Commit"| Outbox
    
    Outbox -.->|"4. CDC (Debezium)"| Poller
    Poller -->|"5. Produce Event"| Queue
    
    Queue -->|"6. Consume"| PSPWorker
    PSPWorker <-->|"7. Sync HTTP/ISO8583 (2-5s)"| Bank
    PSPWorker -->|"8. Retry Failures"| DLQ
    PSPWorker -->|"9. Update DB: Authorized"| DB
    
    Bank -.->|"10. Nightly Settlement File"| Reconciler
    Reconciler -->|"11. Verify vs DB"| DB
```

---

## 6. Critical Concepts (Must Apply)

### A. Finite State Machine (FSM)
Payments are complex. You cannot just use boolean flags. You must define a strict state machine to prevent illegal transitions (e.g., cannot `Refund` a `Failed` payment).
*   `CREATED` -> `AUTHORIZING` -> `AUTHORIZED` -> `CAPTURING` -> `SUCCEEDED`

### B. Distributed Locking (Double Charge Prevention)
*   **Scenario**: User clicks "Pay" twice rapidly. Requests hit two different servers.
*   **Solution**:
    1.  **Optimistic Locking** (Database): `UPDATE payments SET status='PROCESSING' WHERE id=1 AND status='CREATED'`. The second attempt receives `0 rows updated` and fails.
    2.  **Pessimistic Locking** (Redis/Zookeeper): `AcquireLock(payment_id)`.

### C. The Daily Batch (Reconciliation) 🕵️‍♀️
*   **The Truth**: Your database is not the source of truth. The **Bank** is.
*   **Problem**: Network timeouts ("Unknown State"). We thought the charge failed, but the Bank says it succeeded.
*   **Solution**:
    1.  Download the "Settlement File" (CSV) from the Bank at midnight.
    2.  Iterate through every row.
    3.  Match against our DB.
    4.  **Self-Healing**: If Bank says "Success" and we have "Failed", we fix our DB and credit the merchant.

---

## 7. Advanced Patterns

### A. Circuit Breakers (Resilience)
*   **Scenario**: The external Bank API goes down or becomes slow.
*   **Risk**: Our worker threads all hang waiting for the Bank -> We run out of threads -> Our whole platform crashes (Cascading Failure).
*   **Solution**: Wrap external calls in a **Circuit Breaker**. If 50% of calls fail, "Trip" the breaker and fail fast instantly for 30s so our system recovers.

### B. ISO 8583 (Message Format)
*   *Staff-Level Detail*: Banks don't use JSON. They use **ISO 8583** (a bitmap-based binary protocol) or **XML**.
*   *Design*: Your "PSP Worker" isn't just an HTTP client; it's a **Gateway** that translates internal JSON objects into banking protocols.

---

## 8. Edge Cases

1.  **The "Ghost" Charge**: App crashes after sending request to Bank but before receiving response.
    *   *Fix*: The Reconciliation Batch will catch this 24h later.
2.  **Currency Precision**: Never use `float` or `double`. Use `long` (store cents/micros) or `BigDecimal`. floating point math errors ($0.1 + 0.2 != 0.3$) cause accounting fraud.

---

## 10. Deep Dive: Internal Consistency (Saga vs. 2PC)
You asked about **Sagas** and **Two-Phase Commit (2PC)**.
*   **External Systems (Banks)**: You **CANNOT** use 2PC or Sagas because banks don't participate in your distributed transaction context. You must use **Reconciliation** (Section 6C).
*   **Internal Systems (Microservices)**: You **SHOULD** use Sagas.
    *   *Scenario*: Payment Service -> Wallet Service -> Notification Service.
    *   **Orchestration Saga**: The Payment Service acts as the "Conductor".
    *   **Step 1**: Charge Card (Success).
    *   **Step 2**: Credit Wallet (Fail?).
    *   **Compensation**: If Step 2 fails, the Conductor sends a `Refund` command to the Payment Service to undo Step 1.

## 11. The Payment State Machine (FSM) ⚙️
A rigid State Machine prevents illegal operations (like refunding a failed charge).

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> AUTHORIZING
    AUTHORIZING --> AUTHORIZED : Bank Success
    AUTHORIZING --> FAILED : Bank Decline
    
    AUTHORIZED --> CAPTURING : Ship Goods
    CAPTURING --> SUCCEEDED : Funds Settled
    
    AUTHORIZED --> VOIDED : User Cancel
    SUCCEEDED --> REFUNDED : Merchant Refund
    
    FAILED --> [*]
    VOIDED --> [*]
    REFUNDED --> [*]
```

---

## 13. Critical Security: PCI DSS Tokenization 🔒
*   **The Rule**: You **NEVER** store raw credit card numbers (`4242 4242...`) in your DB. Doing so requires "PCI Level 1" compliance (expensive audits, intense security).
*   **The Solution**: **Tokenization**.
    1.  **Frontend**: User enters card in a hosted iframe (served by a Token Vault provider).
    2.  **Vault**: Exchanges PAN (Primary Account Number) for a Token (`tok_123`).
    3.  **Your Server**: Only receives `tok_123`. You save this in your DB.
    4.  **Charge**: You send `tok_123` to the PSP. The PSP resolves it to the PAN internally.
    *   *Benefit*: If your DB is hacked, attackers only get useless tokens.

## 14. Async Reliability Patterns 📨
### A. Dead Letter Queues (DLQ)
*   **Scenario**: A message in the Kafka Queue is malformed or causes the Worker to crash (Poison Pill).
*   **Loop**: Worker crashes -> Restart -> Read same message -> Crash again (Infinite Loop).
*   **Fix**: After 3 retries, move the message to a **DLQ** (a side queue). Engineers inspect the DLQ manually.

### B. Webhooks (Notifications)
*   **Problem**: How does the Merchant know the payment succeeded?
*   **Solution**: **Webhook Dispatcher**.
    *   Send POST request to `https://merchant.com/hooks`.
    *   **Reliability**: If Merchant returns `500` or timeout, retry with **Exponential Backoff** (1s, 2s, 4s, 8s...). Retrying forever ddos-es them; stop after 72h.


## 9. Deep Dive: Scaling the Reconciliation Batch (Staff Level)

### The Problem
*   **Input**: A 50GB Settlement File from Visa (500M rows).
*   **Constraint**: Must process in < 2 hours.
*   **Bottleneck**: A single python script reading line-by-line takes 30 hours.

### The Solution: MapReduce / Partitioning
1.  **Split**: The "Master" node splits the big CSV file into 100 chunks of 500MB each (Logic: Byte-range offsets).
2.  **Map (Workers)**: Spin up 100 Worker nodes (Lambdas/K8s Pods).
    *   Each worker reads its 500MB chunk.
    *   For each row: `SELECT status FROM payments WHERE id = {csv_id}`.
    *   *Optimization*: Use **Batch Get** (fetch 1000 IDs at a time) to reduce DB roundtrips.
3.  **Reduce**: Workers write "Mismatches" to a separate table or queue.
    *   `INSERT INTO reconciliation_failures (id, bank_status, db_status) ...`
4.  **Finalize**: A final job scans the `reconciliation_failures` table and alerts the Finance Team.

### Result
*   30 Hours -> 15 Minutes (Theoretical linear scaling).

