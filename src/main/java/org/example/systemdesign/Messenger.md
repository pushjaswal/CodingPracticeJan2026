# System Design Interview Guide: Messenger (WhatsApp) 📱

This guide covers the design of a **Mobile-First, End-to-End Encrypted** messaging app.
This is a "Client-Side Truth & Security" problem.

> **Note**: Unlike **Slack** (Server = Truth, Searchable), **WhatsApp** (Device = Truth, Encrypted). The server is just a "dumb pipe" that passes encrypted blobs.

---

## 1. Requirements Clarification

### Functional Requirements
*   **1:1 Chat**: Real-time text/media.
*   **Group Chat**: Up to 1000 users.
*   **Status Indicators**: Sent (Server), Delivered (Device), Read (User).
*   **Online Presence**: Last seen / Online.
*   **Multi-Device**: Phone is primary, Web is secondary.

### Non-Functional Requirements
*   **Privacy**: **End-to-End Encryption (E2EE)**. Even we (the server) cannot read messages.
*   **Latency**: < 100ms globally.
*   **Offline Support**: Must work when network is flaky (Airplane mode -> Queue -> Send).
*   **Scale**: 2B Users. 100B messages/day.

---

## 2. API Design 🔌

### A. Send Message
*   **Endpoint**: `POST /v1/messages`
*   **Request**:
    ```json
    {
      "to_user_id": "bob_456",
      "content_type": "text/plain",
      "content_encrypted": "base64_blob...",
      "timestamp": 1700000000
    }
    ```
*   **Response**: `200 OK` (Message ID and Server Timestamp)

### B. Sync Messages (Pull)
*   **Endpoint**: `GET /v1/messages/sync`
*   **Params**: `last_message_id` (Cursor)
*   **Response**:
    ```json
    {
      "messages": [ ... ],
      "next_cursor": "msg_999"
    }
    ```

### C. Upload PreKeys (Signal Protocol)
*   **Endpoint**: `POST /v1/keys/prekeys`
*   **Request**:
    ```json
    {
      "identity_key": "pub_key_A...",
      "signed_prekey": "pub_key_B...",
      "one_time_prekeys": ["pub_key_C", "pub_key_D"]
    }
    ```

---

## 2. High-Level Architecture

### Diagram

### Diagram

```mermaid
graph TD
    subgraph "Client A (Sender)"
        UI_A[Chat UI]
        LocalDB_A[("SQLite<br/>(Queue)")]
        E2EE_A[Encryption Engine]
    end
    
    subgraph "Client B (Receiver)"
        UI_B[Chat UI]
        LocalDB_B[("SQLite<br/>(Inbox)")]
        E2EE_B[Decryption Engine]
    end
    
    subgraph "Edge / Connection"
        LB[Load Balancer]
        Gateway["Chat Gateway"]
    end
    
    subgraph "Control Plane"
        Auth[Auth Service]
        KeySvc["Key Directory<br/>(Public Keys)"]
        PushSvc["Push Service"]
    end
    
    subgraph "Storage"
        MsgDB[("Message Store<br/>(Cassandra)")]
        UserDB[("User DB<br/>(MySQL)")]
        Redis[("Presence Cache")]
    end
    
    %% Setup
    Auth <--> UserDB
    UI_A -.->|"Login/Keys"| KeySvc
    
    %% Send Flow (Local -> Network)
    UI_A -->|"1. Type & Send"| LocalDB_A
    LocalDB_A -->|"2. Process Queue"| E2EE_A
    E2EE_A -->|"3. Connect & Send"| Gateway
    
    %% Server Processing
    Gateway -->|"4. PERSIST"| MsgDB
    MsgDB -.->|"ACK"| Gateway
    Gateway -->|"5. ACK (Sent)"| LocalDB_A
    
    %% Delivery Flow
    Gateway -->|"6. Check Presence"| Redis
    Gateway -- "Online" --> MobileB_Socket[Socket Connection]
    Gateway -- "Offline" --> PushSvc
    
    %% Receive Flow (Network -> Local)
    MobileB_Socket -->|"7. Receive Blob"| LocalDB_B
    PushSvc -.->|"7b. Wake Up"| LocalDB_B
    
    LocalDB_B -->|"8. Decrypt"| E2EE_B
    E2EE_B -->|"9. Show"| UI_B
    
    %% Receipt
    LocalDB_B -->|"10. ACK (Delivered)"| Gateway
    Gateway -->|"11. Delete"| MsgDB
    Gateway -->|"12. Fwd ACK"| LocalDB_A
```

---

## 3. Deep Dive: End-to-End Encryption (Signal Protocol) 🔐
*   **The Constraint**: Server must **never** see plaintext.
*   **The Protocol**: **Double Ratchet** (Signal Protocol).
*   **Keys**:
    1.  **Identity Key**: Long-term user identity.
    2.  **Pre-Keys**: One-time use keys uploaded to server.
*   **Establishment (X3DH)**:
    *   User A fetches User B's **Pre-Key** from `Key Directory`.
    *   User A generates a **Shared Secret** locally.
    *   User A encrypts message with Shared Secret.
*   **Forward Secrecy**: Every message generates a *new* ephemeral key. If Hacker steals your key today, they cannot read yesterday's messages.
*   **Group Chat**: Uses **Sender Keys**. User A generates a "Chain Key" and encrypts it specifically for B, C, and D.

---

## 4. Deep Dive: Delivery Receipts (The Ticks) ✅
1.  **Clock Icon (Pending)**: Message is in `SQLite` on Phone A. Network is down.
2.  **One Tick (Sent)**: Message reached `Gateway`. Saved to Cassandra (Temporary). Server sends `ACK_SENT` to A.
3.  **Two Ticks (Delivered)**: `Gateway` pushed message to Phone B. Phone B sent `ACK_DELIVERED`. Server fwds to A.
4.  **Blue Ticks (Read)**: User B opened the chat UI. Phone B sends `ACK_READ`. Server fwds to A.

---

## 5. Deep Dive: Offline & Push Notifications 💤
*   **Problem**: Mobile B is in sleep mode (iOS suspends background apps). WebSocket is dead.
*   **Solution**: **Third-Party Push (APNS/FCM)**.
    1.  Gateway sees B is disconnected (Redis).
    2.  Gateway saves Encrypted Blob next to `UserID` in Cassandra.
    3.  Gateway calls **FCM/APNS**: "Wake up User B! New Message."
    4.  Phone B wakes up (in background), connects to WebSocket, pulls "Pending Messages", stores in SQLite, and displays local notification.

---

## 6. Deep Dive: Storage (Temporary vs Permanent) 💾
*   **Slack**: Server stores history forever.
*   **WhatsApp**: Server stores messages **only until delivered**.
    *   Once User B Acks delivery, Server **deletes** the message.
    *   *Exception*: "Multi-Device" (Web) requires storing history for ~30 days encrypted, so the Web Client can sync.
*   **Database**: **Cassandra**.
    *   Write-heavy.
    *   Key: `UserID`. Value: `List<EncryptedBlob>`.

---

---

## 7. Deep Dive: Media Handling (Images/Video) 🖼️
*   **Problem**: Cannot send 50MB video over WebSocket.
*   **Flow**:
    1.  Phone A encrypts Image -> `EncryptedBytes`.
    2.  Phone A uploads `EncryptedBytes` to **Blob Storage (S3)**.
    3.  Phone A sends Text Message to B: `{"type": "image", "url": "s3://...", "key": "decryption_key"}`.
    4.  Phone B downloads Blob.
    5.  Phone B uses `decryption_key` to view image.
    *   *Security*: S3 only sees garbage data. Only A and B have the key to decrypt the pixels.

---

## 8. Deep Dive: The Double Ratchet (Encryption Math) 🔐
*   **The Goal**: If a hacker steals your key at `T=10`, they cannot read `T=9` (Forward Secrecy) or `T=11` (Break-in Recovery).
*   **The "Double" Protocol**:
    1.  **Symmetric Ratchet (The Chain)**:
        *   Used for sending a stream of messages *without* a reply.
        *   Formula: `KDF(ChainKey) -> {NewChainKey, MessageKey}`.
        *   Ideally, `Message Key` is deleted immediately after encryption/decryption.
        *   *Result*: You can't calculate previous keys from the current chain key.
    2.  **Diffie-Hellman Ratchet (The Reset)**:
        *   Used when the conversation "ping-pongs" (A talks, then B talks).
        *   When B replies, they send a new **Public Key**.
        *   A and B perform ECDH to calculate a **New Root Key**.
        *   *Result*: If the old chain was compromised, the connection "self-heals" with fresh entropy.

## 9. Deep Dive: Group Chat Efficiency (Sender Keys) 📢
*   **Naive Approach (Server-Side Fanout)**:
    *   Alice sends 1 message to Server. Server copies it 1000 times.
    *   *Problem*: Server sees plaintext. **Violates E2EE**.
*   **Client-Side Fanout (1:1)**:
    *   Alice encrypts 1000 times (once for Bob, once for Charlie...).
    *   *Problem*: Alice uploads 50MB for a 50KB image. **Slow & Expensive**.
*   **The Solution: Sender Keys**.
    1.  **Step 0 (One-Time Setup)**:
        *   Alice generates a **Chain Key** (Random 32-byte secret).
        *   Alice encrypts this key **1:1** for every member (Bob, Charlie...) using the standard Signal Protocol.
        *   Alice sends these "Key Distribution Messages" to the Server. Server routes them.
        *   *Cost*: `O(N)` (Happens once per session/rotation).
    2.  **Step 1 (Usage - The Fan-Out)**:
        *   Now that everyone has the Key...
        *   Alice encrypts a 5MB Video **Once** using the Chain Key.
        *   Server fans out the **Binary**.
        *   Receivers decrypt using the stored Key.
    3.  **Validation**: If Bob leaves the group, Alice rotates the key (Repeating Step 0 for remaining members).

## 10. Deep Dive: Push Notifications (Waking the Dead) 🔔
*   **Scenario**: Bob force-quit the app. WebSocket is dead.
*   **The Flow**:
    1.  **Gateway** detects Bob is offline. Writes blob to DB.
    2.  **Gateway** calls `FCM` (Android) or `APNS` (iOS).
    3.  **Payload**: `{"id": "msg_123", "content-available": 1}` (Silent Push).
    4.  **The OS (iOS/Android)** receives the signal.
    5.  **Wake Up**: OS launches the app in a background process (for ~30 seconds).
    6.  **Fetch**: App connects to Gateway, downloads msg, decrypts, and **Locally** schedules a notification banner.
## 11. Deep Dive: Large Groups at Scale (The Fan-Out) 🚀
*   **The Problem**: Alice sends a photo (1MB) to a group of 1024 people.
*   **The Solution: Server-Side Fan-Out + Sender Keys**.
    *   **Step 1 (Encryption)**: Alice encrypts the photo **once** with the `Group Chain Key`.
    *   **Step 2 (Upload)**: Alice uploads **1 Copy** (1MB) to the Server. `Target: GroupID`.
    *   **Step 3 (Async Dispatch)**:
        *   Gateway does *not* loop 1024 times.
        *   Gateway publishes a **Job** to Kafka: `Topic: GroupMessages`, Key: `GroupID`.
    *   **Step 4 (The Worker)**:
        *   **Group Service** picks up the Job.
        *   Fetches Members: `[Bob, Charlie, ... 1024 others]`.
        *   **Batching**: Splits list into batches of 100 (e.g., partitioned by "Hosting Gateway").
        *   Sends "Batch Push" commands to relevant Gateways.
    *   **Complexity**:
        *   **Sender**: `O(1)` (Upload 1 msg).
        *   **Gateway**: `O(1)` (Ack Sender, Publish Event).
        *   **Cluster**: `O(N)` (Distributed across many nodes).

### Group Fan-Out Diagram
```mermaid
graph LR
    subgraph "Sender (Alice)"
        A[Mobile] -->|"1. Upload (1x)"| GW[Gateway]
    end
    
    subgraph "Async Pipeline"
        GW -->|"2. Publish Event"| Kafka[["Kafka<br/>Topic: GroupMsgs"]]
        Kafka -->|"3. Consume"| Worker[Group Worker]
        Worker -->|"4. Lookup Members"| GroupDB[(Group DB)]
        Worker -->|"5. Batch Dispatch"| Q[Dispatch Queue]
    end
    
    subgraph "Receivers"
        Q -->|"Push"| B[Bob]
        Q -->|"Push"| C[Charlie]
        Q -->|"Push"| D[Dave]
    end
```

---

## 12. Principal Level Extensions (OpenAI Context) 🧠
At a Principal level, you must address the **Intersection of AI and Privacy**.

### A. The "E2EE Moderation" Paradox 🛡️
*   **Problem**: If messages are E2EE, how do we stop CSAM (Child Safety) or Terrorism? OpenAI cares deeply about Safety.
*   **Solution**: **Client-Side Scanning (Perceptual Hashing)**.
    *   Before encryption, the **Phone** runs a lightweight ML model (e.g., Apple's NeuralHash).
    *   It generates a hash of the image.
    *   It checks the hash against a **blinded** local database of known bad hashes.
    *   *Trade-off*: Privacy activists hate this, but it's the only way to combine E2EE with Safety.

### B. On-Device Semantic Search (RAG on Phone) 🔎
*   **Problem**: Keyword search ("dinner") fails. User wants "Where did we agree to eat?".
*   **Solution**: **Local Vector Store (SQLite VSS)**.
    1.  Phone downloads a tiny Embedding Model (e.g., 50MB Quantized BERT).
    2.  As messages arrive, Phone generates vectors locally.
    3.  Vectors are stored in a local Vector DB.
    4.  Search happens **entirely offline**. Server sees nothing.

### C. Agents as First-Class Citizens 🤖
*   **Concept**: ChatGPT isn't just a "bot", it's a User.
*   **Architecture**:
    *   **Agent Protocol**: Standardized schema for "Tool Use" within chat (e.g., `/schedule meeting`).
    *   **Inference Stream**: The "Typing Indicator" isn't binary. It streams tokens.
    *   **Human-in-the-Loop**: A pattern where an Agent drafts a reply, but the User must approve (Crypto-sign) it before sending.
