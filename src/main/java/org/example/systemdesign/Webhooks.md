# System Design Interview Guide: Webhook System (Stripe Style) 🪝

This guide covers the design of a **Reliable, Secure, Third-Party Notification System**.
This is a "Delivery Guarantee & Security" problem.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Registration**: Users register an endpoint (`https://api.startup.com/events`) and subscribe to events (`payment.success`).
*   **Delivery**: When event occurs, System POSTs JSON payload to the URL.
*   **Reliability**: **At-Least-Once Delivery**. If user server is down, we must retry.
*   **Timeline**: Retry for up to 3 days (exponential backoff).

### Non-Functional Requirements
*   **Security**: Authenticity (HMAC Signing) and Internal Network Protection (SSRF).
*   **Isolation**: One slow user (timeouts) should not block others.
*   **Scale**: 1 Billion events/day.

---

## 2. API Design 🔌

### A. Register Webhook Endpoint
*   **Endpoint**: `POST /v1/webhook_endpoints`
*   **Request**:
    ```json
    {
      "url": "https://api.startup.com/events",
      "enabled_events": ["charge.succeeded", "invoice.paid"],
      "version": "2024-01-01"
    }
    ```
*   **Response**: `{"id": "we_123", "secret": "whsec_..."}` (Returns the signing secret)

### B. List Events (Replay/Pull)
*   **Endpoint**: `GET /v1/events`
*   **Params**: `limit=100`, `starting_after=evt_999`.
*   **Response**:
    ```json
    {
      "data": [
        {"id": "evt_1000", "type": "charge.succeeded", "data": {...}}
      ],
      "has_more": true
    }
    ```

---

## 3. High-Level Architecture

### Diagram
```mermaid
graph TD
    subgraph "Event Source"
        App[Internal App]
        DB["Events DB - Immutable Log"]
    end
    
    subgraph "Dispatch Plane"
        API[Webhook API]
        Transformer["Transform Svc - Versioning"]
        Router[Isolation Router]
    end
    
    subgraph "Queue System - Isolation"
        Q_Fast[Fast Lane Queue]
        Q_Slow[Slow Lane Queue]
        Q_Retry["Retry Queue - SQS Delay"]
        DLQ[Dead Letter Queue]
    end
    
    subgraph "Worker Plane"
        Worker["Delivery Worker - HMAC Signer"]
        Proxy["Egress Proxy - SSRF Filter"]
    end
    
    subgraph "External Consumer"
        UserServer[User Webhook URL]
        UserPull[User Pull Worker]
    end

    %% Flow
    App -->|"1. Event"| API
    API -->|"2. Log"| DB
    API -->|"3. Normalize"| Transformer
    Transformer -->|"4. Route"| Router
    
    %% Isolation Routing
    Router -->|"Health > 99%"| Q_Fast
    Router -->|"Health < 99%"| Q_Slow
    
    %% Consumption
    Q_Fast --> Worker
    Q_Slow --> Worker
    Q_Retry -->|"Backoff Done"| Worker
    
    %% Delivery
    Worker -->|"5. Sign & Send"| Proxy
    Proxy -- "6. POST (Push)" --> UserServer
    
    %% Reliability Paths
    Worker -.->|"7a. Failure (5xx)"| Q_Retry
    Worker -.->|"7b. Max Retries"| DLQ
    DLQ -.->|"8. Alert User"| UserPull
    
    %% Pull Pattern (Hybrid)
    UserPull -.->|"9. GET /events (Fallback)"| API
```

---

## 3. Deep Dive: Reliability (Retries & DLQ) 🔁
*   **The Promise**: "We will try to deliver this for 72 hours."
*   **Strategy**: **Exponential Backoff**.
    *   Attempt 1: T=0
    *   Attempt 2: T+5s
    *   Attempt 3: T+5m
    *   Attempt 4: T+30m
    *   ...
*   **Architecture**:
    *   **Main Queue**: Immediate delivery.
    *   **Retry Queues (Leveled)**: `retry-5s`, `retry-1h`. SQS works well here (DelaySeconds).
    *   **Dead Letter Queue (DLQ)**: After 20 attempts, give up. Move to DLQ for manual inspection. User sees "Failed" in dashboard.

---

## 4. Deep Dive: Security (HMAC & SSRF) 🛡️

### A. HMAC Signing (Authentication)
*   **Problem**: User receives a POST. How do they know it's *us* and not a hacker spoofing us?
*   **Solution**: Shared Secret.
    *   Algorithm: `HMAC-SHA256(Payload + Timestamp, Secret)`.
    *   Header: `X-Stripe-Signature: t=161000,v1=abc...`.
    *   User validates signature locally.
    *   **Timestamp** protects against **Replay Attacks**.

### B. SSRF Prevention (The "localhost" Attack) 🚫
*   **Problem**: Malicious User registers `http://localhost:8080/admin/delete_db` as their webhook URL.
*   **Attack**: When we send the event, our server calls *itself* (or internal AWS metadata service `169.254.169.254`) and deletes the DB.
*   **Solution**: **Egress Proxy**.
    *   Delivery Workers NEVER talk to the internet directly.
    *   They talk to a **Proxy (Squid/Envoy)**.
    *   Proxy has a **Denylist**: Block `127.0.0.0/8`, `10.0.0.0/8`, `192.168.0.0/16`.
    *   Proxy performs DNS resolution and ensures IP is public.

---

## 5. Deep Dive: Tenant Isolation (The "Noisy Neighbor") 🔊
*   **Problem**: `StartupA` registers a webhook that always times out (30s).
*   **Impact**: Delivery Workers get stuck waiting. `StartupB`'s events are delayed.
*   **Solution**: **Partitioning / Sharding**.
    *   **Pools**: Separate "Fast Lane" (Historic success > 99%) and "Slow Lane" (Historic success < 50%).
    *   **Circuit Breaker**: If `StartupA` fails 10 times in a row, temporarily stop sending (or move to low-priority queue) for 5 minutes.

---

## 6. Deep Dive: Ordering Guarantees 🔢
*   **Problem**: Event `Charge.Created` (T=1) and `Charge.Refunded` (T=2).
*   **Race**: If `Refunded` arrives before `Created`, the User's logic breaks.
*   **Reality**: Strict ordering is **Impossible** at 100% scale with Retries. (If T=1 fails and T=2 succeeds, T=1 will arrive later).
*   **Solution**: **Idempotency & Timestamps**.
    *   We send `created_at` in the payload.
    *   User code must handle out-of-order events: "If I get Refund before Charge, I create a 'Pending Charge' record".

---

## 7. Principal Level Extensions 🧠
At the Principal level, you worry about **Developer Experience** and **Architecture Limits**.

### A. User-Facing Debuggability (The "Stripe Dashboard") 🕵️‍♂️
*   **The Problem**: A user says "I didn't get the webhook". You say "We sent it 5 times". It's a he-said-she-said.
*   **Solution**: **Traceability**.
    *   We must store the **Full HTTP Request & Response** (Headers, Body, Status Code) for *every single attempt*.
    *   **Scale**: 1B events * 5 retries = 5B records/day.
    *   **Storage**: Do NOT put this in the main DB. Use **S3 + Athena** or **Elasticsearch** (TTL 30 days).
    *   **Value**: User can log in to Dashboard, see "Attempt 3 failed with 500 Internal Server Error", and fix their server.

### B. Payload Versioning 📅
*   **The Problem**: You rename `user_id` to `customer_id` in the event JSON. You break 50% of your customers.
*   **Solution**: **Snapshot Versioning**.
    *   When a User registers a webhook, they lock it to `API Version 2024-01-01`.
    *   Transformation Layer: Before dispatch, we convert the internal event to the *User's pinned version*.

### C. The "Firehose" Limit (Push vs Pull) 🌊
*   **The Problem**: Large Enterprise User generates 1000 events/sec. Webhooks (Push) will DDoS them.
*   **Solution**: **Hybrid Push/Pull**.
    *   If velocity > 100/sec, we **stop sending webhooks**.
    *   Instead, we send a single "Signal" webhook: *"You have new events. Please fetch them."*
    *   User calls `GET /v1/events` (Cursor Pagination) to drain the queue at their own pace.
