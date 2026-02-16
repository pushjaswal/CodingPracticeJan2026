# System Design Interview Guide: Slack (Real-Time Messaging)

This guide covers the design of a **Real-Time Collaboration Platform** (like Slack, Discord, or Microsoft Teams).
This is a "high-throughput, stateful connection" problem.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Channels**: Public (`#general`) and Private (`#hiring`).
*   **Direct Messages (DMs)**: 1:1 or small groups.
*   **Presence**: Online/Offline/Away status.
*   **Unread Indicators**: "You have 3 unread messages in #general".
*   **Cross-Device Sync**: If I read a message on my Phone, my Desktop must mark it read instanty.

### Non-Functional Requirements
*   **Latency**: < 100ms for message delivery.
*   **Throughput**: 10M concurrent users. Peak: 100k messages/sec.
*   **Durability**: History is never deleted (Business Compliance).

---

## 2. API Design 🔌
(Hybrid: HTTP for REST, WebSocket for Real-Time)

### A. HTTP (Control Plane)
*   **POST /v1/messages** (Fallback/Bot): `{"channel": "C123", "text": "Hi"}`
*   **GET /v1/channels/{id}/history**: Fetch old messages (Scrollback).

### B. WebSocket (Real-Time Plane)
*   **Connect**: `GET /ws/start?token=abc` -> `101 Switching Protocols`.
*   **Events (Server -> Client)**:
    *   `message.new`: `{"id": "msg_99", "text": "Hello", "sender": "user_1"}`
    *   `presence.update`: `{"user_id": "u1", "status": "online"}`
    *   `typing.start`: `{"user_id": "u1", "channel": "C123"}`

---

## 3. Core Design Decision: Stateful Connections (WebSockets) 🔌
HTTP (REST) is stateless. You pull data.
Chat is pushed. You cannot "Poll" for new messages (too slow/expensive).

*   **The Solution**: **WebSockets**.
*   **Architecture Change**: We need a **Stateful Gateway**.
    *   When User A connects, they hold a persistent TCP connection to `Gateway-Server-01`.
    *   We must track "Where is User A?" in a **Session Store** (Redis). `User_A -> Gateway_01`.

---

## 3. High-Level Architecture

### The Components
1.  **WebSocket Gateway**: Holds 100k active connections per node.
2.  **Session Cache (Redis)**: Maps `UserID -> GatewayID`.
3.  **Message Service**: Receives API calls, validates, persists.
4.  **Pub/Sub (Redis/Kafka)**: Routes new messages to the correct Gateway.
5.  **Data Store**:
    *   *Messages*: **Cassandra / ScyllaDB** (Write-heavy, partition by `ChannelID`, sort by `Timestamp`).
    *   *Users/Channels*: **PostgreSQL** (Relational data).

### Architecture Diagram

```mermaid
graph TD
    subgraph "Clients"
        UserA[User A Phone]
        UserB[User B Laptop]
        UserC[User C Desktop]
    end
    
    subgraph "Edge Layer (Stateful)"
        LB["Load Balancer"]
        GW1["Gateway-1<br/>(Holds A & B)"]
        GW2["Gateway-2<br/>(Holds C)"]
    end
    
    subgraph "Core Services (Stateless)"
        MsgSvc[Logic / Message Service]
        Presence[Presence Service]
        SearchSvc[Search Service]
    end
    
    subgraph "Data Plane"
        RedisSession[("Session Redis<br/>User->Gateway")]
        RedisPubSub[("Redis Pub/Sub<br/>Topic: channel_123")]
        DB[("Cassandra (Messages)")]
        ES[("Elasticsearch")]
    end
    
    subgraph "Async Pipeline"
        CDC[CDC / Debezium]
    end
    
    UserA <-->|"1. WS Connect"| GW1
    UserB <-->|"1. WS Connect"| GW1
    UserC <-->|"1. WS Connect"| GW2
    
    UserC -->|"2. Send to #general"| GW2
    GW2 -->|"3. Forward"| MsgSvc
    MsgSvc -->|"4. Persist"| DB
    
    DB -.->|"Async Log"| CDC
    CDC -->|"Index"| ES
    
    UserA -->|"Search 'Project X'"| SearchSvc
    SearchSvc -->|"Query"| ES
    
    MsgSvc -->|"5. PUBLISH channel_123"| RedisPubSub
    
    RedisPubSub -->|"6. Push Event"| GW1
    RedisPubSub -->|"6. Push Event"| GW2
    
    GW1 -->|"7. Local Loop: Who is in #general?"| UserA
    GW1 -->|"7. Local Loop"| UserB
```

---

## 4. The Fan-Out Problem (Staff Level) 📢
**Scenario**: Someone sends a message to `#announcements` (100,000 users).

### Approach A: The Naive Loop (The Killer)
*   `for user in channel_users: send_push(user)`
*   *Result*: 100k DB lookups + 100k internal RPCs. The sender waits 10s. **Fail**.

### Approach B: The "Push" Optimization (Pub/Sub)
*   **Design**:
    1.  The `Gateway` servers subscribe to Redis Channels they care about.
    2.  If `Gateway-1` has 5,000 users from `#announcements` connected to it:
    3.  It subscribes to `channel:announcements` **ONCE**.
    4.  Redis sends **1 message** to `Gateway-1`.
    5.  `Gateway-1` loops through its *local memory* (fast) and pushes to those 5,000 sockets.
*   *Result*: Network traffic is minimized. 1 DB write -> small # of Redis pushes.

---

## 5. Unread Indicators (The "Little Red Dot") 🔴
Calculating `SELECT COUNT(*) FROM msgs WHERE timestamp > last_read` for every view is too slow.

### The solution: Cursors
1.  **State**: Store `LastReadMessageID` for every `(User, Channel)` pair in Redis.
2.  **Logic**:
    *   When User opens app: Fetch `ChannelMeta` (contains `LatestMessageID`).
    *   Compare `LatestMessageID` vs `MyLastReadID`.
    *   If `Latest > MyLastRead`: Show **Bold**.
    *   (Optional): Keep a separate counter `UnreadCount` incremented on every new message via async worker.

---

## 6. Presence (Online/Offline) 🟢
*   **Heartbeat**: Client sends "ping" every 30s over WebSocket.
*   **Gateway Logic**: Updates `User:Status` in Redis with TTL=45s.
*   **Active Polling**:
    *   When I view my DM list, my client asks: "Status of these 20 users?"
    *   Return from Redis. Do NOT broadcast "User A is Online" to the whole world (O(N^2) explosion).

---

## 7. Deep Dive: Edge Cases
1.  **Thundering Herd (Reconnect)**:
    *   *Scenario*: WiFi blips. 10M users reconnect instantly.
    *   *Fix*: **Randomized Exponential Backoff** (Reconnect in 0-5s).
2.  **Message Ordering**:
---

## 8. Deep Dive: Redis Pub/Sub vs. Kafka 🏎️ vs 🚛
*   **The Question**: Why use Redis (In-Memory) instead of Kafka (Persistent Disk) for the `Pub/Sub` layer?
*   **The Answer**: **Latency vs. Durability**.
    *   **Kafka**: Great for durability ("Don't lose this event"). But Consumers usually "Poll" for data. Latency is 100ms+.
    *   **Redis**: Push-based. Speed is < 1ms.
*   **The Nuance**:
    *   We **already saved** the message to Cassandra/ScyllaDB (Step 4).
    *   The Pub/Sub layer is *only* for **Live, Online Users**.
    *   If Redis drops a packet? The user's app will see a "gap" in message IDs and auto-fetch from Cassandra.
    *   *Critical Rule*: **DB First**. We write to Cassandra *synchronously*. Only if that succeeds do we Publish to Redis. If DB fails, we return `500 Error` to sender. Data is never lost.

## 9. Deep Dive: Unread Cursors (The Red Dot) 🔴
*   **Naive Way**: `SELECT COUNT(*)` (Too slow).
*   **Smart Way (Cursors)**:
    *   Store 1 value per channel: `LastReadMessageID`.
    *   **Storage**:
        *   **Hot**: Redis `Hash: {User: {Channel: ID}}`. (Instant updates).
        *   **Persistence**: **Cassandra**.
        *   **Optimization**: **Write-Behind**. We don't update Cassandra on every scroll. We update Redis instantly, and sync to Cassandra every 10s (batch).
    *   Client UI: "I have read up to ID `100`. The Channel's latest ID is `105`. Therefore, display **(5)** unread."
    *   *Optimization*: If the gap is huge (1M messages), just show **(99+)**. Don't count them all.

## 10. Deep Dive: Typing Indicators ⌨️
*   **The Problem**: "Alice is typing..."
*   **Naive**: Send event on every keystroke. 1000 keystrokes = 1000 WS messages. **DDoS**.
*   **The Fix**: **Throttling**.
    1.  Client sends `TYPING_START` on first keypress.
    2.  Client ignores all keystrokes for 5 seconds.
    3.  Gateway broadcasts `UserA:Typing` to the channel.
    4.  Receiver shows "Typing..." for 5 seconds. If no new event comes, it auto-hides.
    *   *Key Point*: These events are **Ephemeral**. Do NOT store them in Cassandra. If dropped, nobody cares.

## 11. Deep Dive: Media & Files 🖼️
*   **Don't**: Send 5MB images over WebSocket. It blocks the connection for everyone else.
*   **Do**:
    1.  Client uploads image to **S3 (Presigned URL)**.
    2.  S3 returns `url: https://cdn.slack.com/img_123.jpg`.
    3.  Client sends specific message: `Type=IMAGE, Payload={url: ...}` over WebSocket.
    4.  Receivers download image from CDN.

## 12. Deep Dive: Search (Full Text) 🔎
*   **Problem**: Cassandra is great for storage, terrible for "Find message containing 'Project X'".
*   **Solution**: **Elasticsearch** (Dual Write / CDC).
    1.  Message Service writes to Cassandra (Source of Truth).
    2.  **CDC Service (Debezium)** tails Cassandra logs -> Kafka -> **Elasticsearch**.
    3.  User Search Query -> Hits Elasticsearch -> Returns Message IDs -> Fetch full data from Cassandra.

## 13. Deep Dive: Storage Strategy (Infinite Retention) 💾
*   **The Scale**: 100M messages/day = 36B messages/year. "Forever" means Petabytes.
*   **Partitioning Key**: `ChannelID`.
    *   *Risk*: `#general` has 10M messages. Fetching "all messages" creates a "Super Row" that crashes Cassandra.
    *   *Fix*: **Time-Bucket Partitioning**.
    *   Primary Key: `((ChannelID, Month), Timestamp)`.
    *   New partition every month. "Get History" = Query `Month=Oct`, then `Month=Sept`.

*   **Tiered Storage (Hot vs Cold)**:
    *   **Hot Tier (Cassandra/SSD)**: Last 1 year of messages. Fast random access.
    *   **Cold Tier (S3/Parquet)**: Messages > 1 year.
    *   *Worker*: A nightly job moves old partitions from Cassandra to S3 files (Parquet format) and deletes them from DB.
    *   *API*: When user scrolls back 5 years, the API transparently fetches from S3 (slower, but cheap).



