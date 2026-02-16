# System Design Interview Guide: Feature Flag Service

This guide covers the design of a specialized **Feature Flag Service** (like LaunchDarkly, ConfigCat), a common interview question at Stripe, Amazon, and Meta.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Manage Flags**: Create, update, and delete flags (Boolean or Multivariate).
*   **Targeting Rules**: Enable features based on User ID, Region, App Version, or % Rollout.
*   **Evaluation**: Clients (Mobile/Backend) must resolve `get(flag_key, user_context)` -> `value`.
*   **Audit**: specialized logs for who changed what flag and when.

### Non-Functional Requirements
*   **Extreme Scale (Read Heavy)**: 1M+ evaluations per second.
*   **Ultra Low Latency**: Evaluation should take microseconds (effectively zero network latency).
*   **Availability**: The service must never cause the client application to crash or hang.
*   **Consistency**: Eventual consistency is acceptable. Updates should propagate within seconds/minutes.

---

## 2. The Core Design Decision: Local vs. Remote Evaluation
*   **Remote Evaluation**: Client sends `(flag, user)` to server. Server calculates result.
    *   *Pros*: Keeps rules secret.
    *   *Cons*: Network latency (20-100ms) is too slow for 1M TPS. Point of failure.
*   **Local Evaluation (The Winner)**:
    *   Client SDK downloads the **Ruleset** (JSON) periodically or via stream.
    *   SDK evaluates rules locally in memory.
    *   *Pros*: **0ms latency**, works offline, infinite read scalability.
    *   *Cons*: Rules are visible in client code (if mobile/web).

---

## 3. High-Level API Design

### Management API (Admin Console)
```http
PUT /v1/flags/{flag_key}
Body: {
  "default_value": false,
  "rules": [
    { "attribute": "email", "operator": "endsWith", "value": "@stripe.com", "result": true },
    { "rollout_percentage": 20, "result": true }
  ]
}
```

### Client SDK API (Internal)
The client doesn't call an API for every check. It polls for config.
```java
// Initialization (Downloads config from CDN)
FeatureFlagClient client = new FeatureFlagClient("sdk-key");

// Runtime Check (0ms, in-memory)
boolean isEnabled = client.boolVariation("new-checkout-flow", userContext, false);
```

---

## 4. Data Model

### Core Entities
1.  **Flag**: `key`, `name`, `description`, `default_variant`.
2.  **Environment**: `development`, `production`.
3.  **TargetingRule**:
    *   `segments`: List of User IDs or Attributes.
    *   `distribution`: e.g., `{"variant_a": 50, "variant_b": 50}`.
4.  **Segment**: Reusable groups (e.g., "Beta Users").

---

## 5. Architecture Diagram

```mermaid
graph TD
    subgraph "Control Plane - Management"
        Dev[Developer] -->|"UI/API"| AdminSvc[Admin Service]
        AdminSvc -->|"Write"| DB[("Primary DB")]
        DB -->|"CDC / Event"| RuleBuilder[Rule Builder Service]
    end

    subgraph "Distribution Plane - CDN"
        RuleBuilder -->|"Push JSON"| S3[("S3 / Blob Storage")]
        S3 -->|"Cache"| CDN[Global CDN]
    end

    subgraph "Data Plane - Client App"
        App["Application Server / Mobile"] -->|"1. Poll/Stream Rules"| CDN
        
        App -->|"2. Evaluate 'new-feature'"| SDK[Local SDK]
        
        SDK -.->|"3. Async Events"| Analytics[Analytics Collector]
    end
```

---

## 6. Critical Concepts (Must Apply)

### A. Deterministic Hashing (Sticky Bucketing)
*   **Problem**: If you roll out to 20%, User A must *always* be in the 20%, even across server restarts or different devices.
*   **Solution**: consistently hash the User ID and Flag Key.
*   **Formula**: `hash(user_id + flag_key) % 100 <= rollout_percentage`.
*   **Result**: Stateless, consistent evaluation without storing state for every user.

### B. Rule Evaluation Engine (The SDK)
The SDK is the heart of the system. It acts as a mini-database query engine.
1.  Check **Target** rules (Is user explicitly listed?).
2.  Check **Rule** matches (Is region == 'US'?).
3.  Calculate **Rollout** (Hashing).
4.  Fall back to **Default**.

### C. CDN & Caching
*   **Why**: You cannot serve 1,000,000 SDKs directly from your database.
*   **How**: `RuleBuilder` generates a static JSON file (`flags_config.json`) for every environment. This is pushed to a CDN.
*   **Scale**: CDNs handle infinite read load.

---

## 7. Advanced Patterns

### A. Streaming vs Polling
*   **Polling**: SDK requests config every 30s. Simple, robust.
*   **Streaming (SSE)**: Server pushes "Flag Updated" event. Fast propagation (< 1s) but harder to scale connection counts.
*   **Hybrid**: Poll every 5 minutes, but use Stream for "Kill Switch" events.

### B. Analytics & Experimentation
*   **Audit**: We need to know *who* saw *what*.
*   **Mechanism**: The SDK buffers "Assignment Events" (User X saw Variant A) and flushed them asynchronously to a pipeline (Kafka -> Data Warehouse) to correlate features with metrics (Revenue/Crash Rate).

### C. Safety: The "Kill Switch" (SSE Implementation)
*   **Concept**: Instant disablement (< 1s) without waiting for the 5-minute polling interval.
*   **The Architecture**:
    *   **Pub/Sub**: Redis or Kafka topic (`flag-updates`).
    *   **Push Gateway**: A specialized service (Golang/Node) that holds millions of idle SSE/WebSocket connections.
*   **The Workflow**:
    1.  **Trigger**: Admin clicks "Kill" in dashboard -> Writes to DB.
    2.  **Publish**: Admin Service publishes `{"flag": "checkout_v2", "action": "invalidate"}` to Pub/Sub.
    2.  **Publish**: Admin Service publishes `{"flag": "checkout_v2", "action": "invalidate"}` to Pub/Sub.
    3.  **Broadcast**: Push Gateways (subscribed to Pub/Sub) receive the message and broadcast it to all connected SDKs.
    4.  **React**: SDK receives event -> **Immediately** forces a re-fetch of the rules or flips the flag logic to `false`.
*   **Why Hybrid?**: Keeping millions of connections open is expensive. We often only use SSE for *invalidation* signals (tiny payload), while using standard polling for the heavy JSON config downloads.
*   **Alternative (Simpler)**: **Short TTL Polling**.
    *   Instead of holding connections, clients poll every 30 seconds.
    *   *Trade-off*: Kill switch takes 30s to propagate. Much cheaper to implement, but riskier for critical outages. For truly "Instant" (sub-second) safety, **SSE is the standard**.

---

## 8. Edge Cases & Resilience
1.  **CDN Down**: SDK uses cached rules from local storage (or hardcoded defaults).
2.  **SDK Crash**: Wrap evaluation in `try/catch`. If logic fails, return `default_value`.
3.  **Boot Storm**: If 10,000 servers restart at once, they all hit the CDN. Use **Jitter** (random delay) in polling intervals.
