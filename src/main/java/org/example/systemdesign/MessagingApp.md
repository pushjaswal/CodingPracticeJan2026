# System Design: Multi-Feature Messaging App (WhatsApp Scale)

**Scope**: Design a global messaging platform supporting 2 Billion DAU.
**Key Features**: 1:1 Chat, Group Chat, Status (Stories), E2E Encryption.

---

## 1. Requirements & Constraints 📉

### 1.1 Scale (The "Trillion" Problem)
*   **Users**: 2 Billion Active.
*   **Messages**: 100 Billion per day (~1.2 Million/sec average, 5M/sec peak).
*   **Constraint**: Low Latency (< 100ms delivery) and High Availability (Always writeable).

### 1.2 The "Privacy" Constraint
*   **Principal Requirement**: The server **MUST NOT** be able to read messages.
*   **Implication**: We cannot store a "search index" of messages on the server. Search must be local on the device.
*   **Storage**: Server only holds messages until they are delivered. After delivery, they are deleted (or stored purely as encrypted blobs for multi-device sync).

---

## 2. Architecture: "The Persistent Funnel" 🌪️

We move away from HTTP (Request/Response) to **Persistent Connections**.

```mermaid
graph TD
    subgraph "Clients"
        Alice["Alice (Sender)"]
        Bob["Bob (Receiver)"]
    end

    subgraph "Edge Layer"
        LB[Global Load Balancer]
        Gateway["Chat Gateway (WebSocket/TCP)"]
    end

    subgraph "Core Services"
        Session["Session Service (User Online?)"]
        Group["Group Service (Fan-out)"]
        Offline["Offline Mailbox (Cassandra)"]
    end

    Alice -->|"1. Send Msg (Encrypted)"| LB
    LB --> Gateway
    Gateway -->|"2. Lookup Bob"| Session

    Session --"3a. Bob Online"--> Gateway
    Gateway -->|"4. Push Msg"| Bob

    Session --"3b. Bob Offline"--> Offline
    Offline -->|"Stored until Reconnect"| Gateway
```

### 2.1 Connection Protocol: MQTT vs WebSocket
*   **Choice**: **WebSocket** (or custom TCP protocol like Signal).
*   **Why**:
    *   **Bi-directional**: Server pushes "New Message" instantly.
    *   **Keep-Alive**: Small heartbeat packets keep the NAT tunnel open.
    *   **Scale**: One Gateway server (Go/Erlang) can hold 500k concurrent connections.

---

## 3. End-to-End Encryption (The "Signal" Protocol) 🔐

This is the differentiator between "App" and "Platform".

### 3.1 The Double Ratchet
We use the **Signal Protocol** (used by WhatsApp).
1.  **X3DH (Extended Triple Diffie-Hellman)**: To establish the initial shared secret key *asynchronously* (even if Bob is offline).
    *   Alice fetches Bob's "Pre-Key" from the server.
    *   Alice derives the `RootKey`.
2.  **Double Ratchet**: Every message sends a new ephemeral key.
    *   *Prop*: **Forward Secrecy**. If a hacker steals your key today, they cannot read yesterday's messages.
    *   *Prop*: **Self-Healing**. If a hacker misses a message, they can't decrypt future ones until the ratchet resets.

### 3.2 Implication for Server
The server sees only opaque blobs:
```json
{
  "sender": "Alice",
  "recipient": "Bob",
  "payload": "8f92a3b... (Encrypted Bytes)",
  "key_id": 1042
}
```
The server acts as a **dumb pipe**.

---

## 4. Message Delivery Logic (The Ticks) ✅

The state machine for a message is critical for UX.

1.  **Clock Icon**: Message in Alice's local DB, not sent to server.
2.  **One Tick**: Ack from Server ("I have received it").
3.  **Two Ticks**: Ack from Bob's Device ("I have downloaded it").
    *   *Implementation*: Bob's client sends a hidden `AckPacket` back through the Gateway.
4.  **Blue Ticks**: "Read Receipt" sent when Bob opens the UI.

---

## 5. Group Messaging: Fan-Out Strategy 🗣️

**Scenario**: Alice sends a message to "Family Group" (10 people).

### 5.1 Client-Side Fan-out (Bad)
Alice sends 10 distinct messages to the server.
*   *Pros*: Server is simple.
*   *Cons*: Kills Alice's battery and bandwidth.

### 5.2 Server-Side Fan-out (Good)
Alice sends **1 message** to the server (`gid: family_group`).
1.  Server looks up `GroupService` -> get Members `[Bob, Charlie, Dave...]`.
2.  **Sender Key Distribution**: Alice generates a "Sender Key" and shares it with the group *once*.
3.  Server copies the encrypted blob into the `Offline Mailbox` of all 10 members.

---

## 6. Core API & Data Models 💻

### 6.1 Gateway API (WebSocket Events)

**Client -> Server**
```protobuf
message UpstreamMessage {
  oneof payload {
    ChatMessage chat = 1;
    AckMessage ack = 2; // For connection keep-alive + delivery receipt
    PresenceUpdate presence = 3; // "I am typing..."
  }
}
```

**Server -> Client**
```protobuf
message DownstreamMessage {
  oneof payload {
    ChatMessage chat = 1;
    GroupNotification group_change = 2; // "Bob left the group"
  }
}
```

### 6.2 Storage Model (HBase / Cassandra)
We need massive write throughput for the "Offline Mailbox".

```sql
-- "Inbox" for users who are offline
CREATE TABLE offline_mailbox (
    user_id uuid,
    message_id timeuuid, -- Chronological sort
    encrypted_payload blob,
    sender_id uuid,
    expires_at timestamp, -- TTL (e.g., 30 days)
    PRIMARY KEY ((user_id), message_id)
) WITH CLUSTERING ORDER BY (message_id ASC);
```

### 6.3 Redis (Presence & Routing)
Where is Bob connected?
*   `Key`: `user:bob_123`
*   `Value`: `gateway_server_ip: 10.0.0.42`

---

## 7. Operational Excellence

### 7.1 Thundering Herd (New Year's Eve)
*   **Problem**: At 00:00, traffic spikes 10x.
*   **Solution**: **Over-provisioning** Gateways and **Degrading Features**.
    *   *Load Shedding*: Disable "Typing Indicators" and "Status Updates". Prioritize Text Messages.
    *   *Backpressure*: If Cassandra is slow, stop accepting ACKs, only accept new Messages.

---

## 8. Summary for the Interview
1.  **Security First**: Start with Signal Protocol. "If it's not E2E encrypted, it's not a modern chat app."
2.  **Persistent Connections**: "We don't poll. We keep a socket open."
3.  **Group Optimization**: "Server-side fan-out with Sender Keys saves mobile battery."
