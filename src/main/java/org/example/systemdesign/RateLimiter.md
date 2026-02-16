# System Design Interview Guide: Distributed Rate Limiter 🛑

This guide covers the design of a **High-Scale, Distributed Rate Limiter** (e.g., controlling traffic to an LLM API).
This is a "Concurrency & Correctness" problem.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Granularity**: Limit by UserID (`user_123`), IP, or API Key.
*   **Rules**:
    *   10 requests / second.
    *   1000 requests / hour.
*   **Feedback**: Return `429 Too Many Requests` + `Retry-After: 5s` header.

### Non-Functional Requirements
*   **Latency**: Must be blazing fast (< 5ms). The limiter is on the critical path.
*   **Accuracy**: "Approximate" is okay (over-limiting is better than crashing).
*   **Scalability**: 100M concurrent users.

---

## 2. API Design 🔌
(This is mostly an Internal gRPC Service, but can be maintained via config API).

### A. Check Limit (Internal)
*   **RPC**: `AllowRequest(user_id, action_key, cost)`
*   **Response**:
    ```protobuf
    message AllowResponse {
      bool allowed = 1;
      int32 remaining_tokens = 2;
      int32 retry_after_ms = 3;
    }
    ```

### B. Update Rules (Config API)
*   **Endpoint**: `POST /v1/limits/rules`
*   **Request**:
    ```json
    {
      "entity_type": "USER",
      "limit": 100,
      "window_sec": 60
    }
    ```

---

## 3. High-Level Architecture

### Diagram

```mermaid
graph TD
    subgraph "Clients"
        Client[Mobile / Web]
    end
    
    subgraph "Edge / Gateway"
        LB[Load Balancer]
        Middleware["Rate Limiter Sidecar<br/>(Interceptor)"]
        API[API Server]
    end
    
    subgraph "Control Plane"
        Redis[("Redis Cluster<br/>(Counters)")]
        Config[("Rules DB<br/>(MySQL)")]
        Worker[Config Worker]
    end
    
    %% Flow
    Client -->|"1. Request"| LB
    LB --> Middleware
    Middleware -->|"2. Check Limit (Lua Script)"| Redis
    Redis -- "Allowed" --> Middleware
    Middleware -->|"3. Forward"| API
    Redis -- "Blocked" --> Middleware
    Middleware -- "4. Error 429" --> Client
    
    %% Config Sync
    Config -.->|"Sync Rules"| Worker
    Worker -.->|"Cache Rules"| Middleware
```

---

## 3. Algorithm Selection 🧮

### Option A: Token Bucket 🪣
*   **Concept**: A bucket holds `N` tokens. Refills at `R` tokens/sec.
*   **Pros**: Handles bursts (you can use all `N` tokens at once). Efficient (mem).
*   **Cons**: Complex distributed implementation.

### Option B: Sliding Window Log 📜
*   **Concept**: Keep a sorted set of timestamps for every request. Key=`user_123`, Value=`[10:00:01, 10:00:02]`.
*   **Pros**: 100% limitation accuracy.
*   **Cons**: **Memory Explosion**. Storing 1M timestamps is expensive.

### Option C: Fixed Window Counter 🪟
*   **Concept**: Key=`user_123:10:00`, Value=`5`. Reset every minute.
*   **Pros**: Simple.
*   **Cons**: **Edge Case**. If I send 10 requests at `10:00:59` and 10 at `10:01:01`, I sent 20 requests in 2 seconds. Double the limit.

### Selected: Sliding Window Counter (Redis) ⭐
*   **Concept**: Hybrid. We track usage in the *Current Window* and *Previous Window*.
*   **Formula**: `Count = CurrentCount + (PreviousCount * OverlapPercentage)`.
*   **Why**: Accurate enough, Memory efficient (2 counters per user), Redis optimized.

---

## 4. Deep Dive: Redis & Race Conditions 🏎️
*   **Problem**:
    *   Thread A reads `Count = 9`.
    *   Thread B reads `Count = 9`.
    *   Thread A writes `10`.
    *   Thread B writes `10`.
    *   *Result*: We allowed 11 requests, but counted 10.
*   **Solution: Lua Scripts (Atomicity)**.
    *   In Redis, a Lua script executes **atomically**. No other command runs in between.
    *   Logic:
        ```lua
        local current = redis.call('GET', key)
        if current + 1 > limit then return 0 end
        redis.call('INCR', key)
        return 1
        ```

---

## 5. Deep Dive: Multi-Data Center Replication 🌍
*   **Scenario**: User is in UserNY (East) and UserCA (West). Global limit = 100.
*   **Problem**: If we limit locally, User gets 100 + 100 = 200 requests.
*   **Solution: CRDTs or Gossip**.
    *   For strict limits (e.g., Billing), we must use a **Global Redis** (slow).
    *   For Abuse prevention, we allow **Local Limits** with loose synchronization.
    *   *Strategy*: Divide the limit. US-East gets 50, US-West gets 50.

---

## 6. Deep Dive: "Hot Key" Problem 🔥
*   **Scenario**: Google crawls your site. `IP: 1.2.3.4` sends 1M req/sec.
*   **Problem**: Reads/Writes to Key `rate_limit:1.2.3.4` overload a single Redis Shard.
*   **Solution**: **Local Memory Buffer**.
    *   The API Server caches the "Blocked" status for 1 second in RAM.
    *   If `1.2.3.4` is blocked, return 429 immediately without hitting Redis.
