# System Design: Real-Time Audio/Video Streaming Platform

**Scope**: Design a scalable backbone for streaming AV data.
**Context**: Covers both "User-to-User" (Zoom/Teleop) and "One-to-Many" (Broadcast/Monitoring).

---

## 1. Requirements & Constraints ⏱️

### 1.1 The "Latency Spectrum" (Principal Insight)
In streaming, you cannot have Low Latency, High Quality, and Low Cost simultaneously. Pick two.

| Tier | Latency | Protocol | Use Case | Constraint |
| :--- | :--- | :--- | :--- | :--- |
| **Ultra Low** | < 200ms | **WebRTC (UDP)** | Teleoperation, Remote Assist | Hard to scale to >1k viewers. |
| **Low** | 2s - 5s | **LL-HLS / DASH** | Sports Broadcasting | Complex CDN requirements. |
| **Standard** | 10s - 30s | **HLS (TCP)** | Fleet Replay, Netflix | Highly cacheable, cheap. |

### 1.2 Scale Numbers
*   **Ingest**: 10,000 concurrent streams (Robot Fleet).
*   **Egress**: 100,000 viewers (Ops Center + Public Dashboard).
*   **Bitrate**: 4K Video @ 20Mbps (Source).

---

## 2. Architecture: Hybrid Pipeline 🧱

We design a **Dual-Path Architecture**: one fast path for operations, one robust path for recording/broadcasting.

```mermaid
graph TD
    subgraph "Signaling & Control"
        Signal["Signaling Service (gRPC)"]
        MetaDB[("Stream State (Cassandra)")]
        Redis[("Hot Cache (Redis)")]
    end

    subgraph "Source (Robot/User)"
        Cam[Camera] --> Enc["Encoder (H.265)"]
        Enc --> IngestLB[Ingest Load Balancer]
        Enc -.->|"Signaling (SDP)"| Signal
    end

    subgraph "Edge Ingestion"
        IngestLB --> SFU["SFU (Selective Forwarding Unit)"]
    end

    subgraph "Path A: Teleoperation (Hot)"
        SFU -->|"RTP/UDP (Raw)"| Operator[Remote Operator]
    end

    subgraph "Path B: Processing (Warm)"
        SFU --> Transcoder[Transcoding Service]
        Transcoder --> Packager[HLS/DASH Packager]
        Packager --> Origin["Origin Store (S3)"]
        Packager -.->|"Index Update"| Redis
    end

    subgraph "Egress (Viewers)"
        Origin --> CDN[CDN Shield Cache]
        Redis -.->|"Manifest Lookup"| CDN
        CDN --> Viewer[Web Dashboard]
    end
    
    Signal --> MetaDB
    Signal --> Redis
```

### 2.1 The Ingestion Protocol: SRT or WebRTC?
*   **Old Way (RTMP)**: EOL, requires TCP (Head-of-Line blocking), high latency.
*   **Principal Choice**: **WebRTC** or **SRT (Secure Reliable Transport)**.
    *   **SRT** is better for high-quality upload over choppy networks (replaces packet loss with slightly higher latency buffer).
    *   **WebRTC** is best for absolute lowest latency (glitchy but fast).

---

## 3. Component Deep Dive 🔬

### 3.1 The SFU (Selective Forwarding Unit)
The SFU is the heart of the "Hot Path".
*   **Function**: Receives 1 stream from Robot, forwards to N Operators.
*   **Why not Mesh?**: Robots cannot upload to 5 different people (Bandwidth limit). SFU acts as a "Router".
*   **Simulcast**: The Robot uploads 3 qualities (High, Med, Low). The SFU detects the *Operator's* bandwidth and forwards the appropriate layer.

### 3.2 Transcoding & Adaptive Bitrate (ABR)
For the "Warm Path", we must support generic web players.
*   **Input**: 4K @ 20Mbps.
*   **Output**: 1080p, 720p, 480p (ladder).
*   **Format**: **CMAF (Common Media Application Format)**.
    *   Allows a single file set to serve both HLS (Apple) and DASH (Android/Web).
    *   **Low Latency HLS**: Uses "Chunked Transfer Encoding" to send video segments *while they are still being generated*.

---

## 4. Scalability & Resilience 📈

### 4.1 Thundering Herd (Live Event)
*   **Scenario**: 5,000 engineers all open the "Crash Replay" dashboard at once.
*   **Solution**: **Request Coalescing** at the CDN Edge.
    *   The Edge Node receives 5,000 requests for `segment_105.m4s`.
    *   It sends **ONLY ONE** request to the Origin.
    *   It caches the response and serves all 5,000 users.

### 4.2 Jitter Buffer Cost
*   **Problem**: In WebRTC, the jitter buffer (holding packets to smooth playback) increases latency.
*   **Tuning**:
    *   **Remote Assist**: `Buffer = 0ms`. Play audio immediately. If packets arrive late, discard them. (Robotic sound is better than delayed sound).
    *   **Monitoring**: `Buffer = 500ms`. Smooth out the glitching for a better UX.

---

## 5. Storage & Compliance 💾

### 5.1 Protocol: "Write Once, Read Many"
Video segments are immutable.
*   Store in **Object Storage (S3)**.
*   Lifecycle Policy:
    *   `Day 0-7`: S3 Standard (Frequent Access).
    *   `Day 8-90`: S3 Infrequent Access (Cheaper).
    *   `Day 90+`: Glacier Instant Retrieval.

### 5.2 Redaction Pipeline
Before writing to disk:
1.  **Decode** Key-Frames (I-Frames).
2.  **Run Seg-Net**: Identify faces/license plates.
3.  **Blur**: Apply Gaussian blur.
4.  **Re-encode**: Save compliant video.
    *   *Trade-off*: Adds 200ms latency + Compute Cost. Do NOT do this on the "Hot Path" (Teleop). Do it in the "Warm Path" (Storage).

---

## 7. Core API & Data Models 💻

### 7.1 Signaling Service (gRPC)
Used to establish the WebRTC Session (Session Description Protocol - SDP exchange).

```protobuf
service StreamSignaling {
  // 1. Robot initiates stream
  rpc StartBroadcast(StreamConfig) returns (SessionOffer);
  
  // 2. Viewer (Operator) requests to join
  rpc JoinStream(JoinRequest) returns (stream SignalingEvent);
}

message StreamConfig {
  string robot_id = 1;
  bool enable_simulcast = 2; // High/Med/Low quality tracks
  EncryptionMode crypto = 3; // AES-128-GCM
}

message SignalingEvent {
  oneof payload {
    string sdp_answer = 1;
    string ice_candidate = 2; // For NAT traversal
    StreamStatus status = 3;
  }
}
```

### 7.2 Storage Data Model (Cassandra/ScyllaDB)
Stores metadata for VOD (Video on Demand) replay.

```sql
CREATE TABLE stream_segments (
    stream_id uuid,
    timestamp_ms bigint,
    quality_level text, -- '1080p', '720p', '480p'
    s3_path text,
    is_redacted boolean,
    PRIMARY KEY ((stream_id), timestamp_ms, quality_level)
) WITH CLUSTERING ORDER BY (timestamp_ms DESC);
```

---

## 8. Deep Dive: Jitter Buffer Algorithms 📉

Jitter (variance in packet arrival) is the enemy of smooth playback.

### 8.1 Fixed vs. Adaptive Buffers
*   **Fixed Buffer (Simple)**: Always wait 200ms.
    *   *Pros*: Predictable.
    *   *Cons*: Fails on bad networks (glitches), adds unnecessary delay on good networks.
*   **Adaptive Buffer (Principal Choice)**:
    *   **Logic**: `TargetBuffer = Avg(Jitter) + 2 * StdDev(Jitter)`.
    *   **Behavior**: If network is stable, buffer shrinks to 20ms (Ultra-Low Latency). If 5G signal gets choppy, buffer grows to 150ms (Smoothness) dynamically.
    *   **Audio Stretch**: To resize the buffer without "skipping", we speed up/slow down audio by 10% (Human ear can't detect it) until buffer is right sized.

## 9. Deep Dive: CDN Caching Strategy 🌍

How to serve 100k viewers watching the same "Live" stream with low latency?

### 9.1 The "Segment" Architecture
*   Video is sliced into `2s` chunks (`segment_100.m4s`, `segment_101.m4s`).
*   **Cache Key**: `/stream_id/quality/segment_id`.

### 9.2 Thundering Herd Protection (Request Coalescing)
*   **Scenario**: 50,000 requests for `segment_101.m4s` hit the Edge PoP at `T=0`.
*   **Mechanism**:
    1.  Edge Node checks Cache: **MISS**.
    2.  Edge Node puts 49,999 requests in a **"Pending Queue"**.
    3.  Edge Node sends **One Request** to Origin.
    4.  Origin Returns Data.
    5.  Edge Node flushes the queue, serving all 50,000 users instantly.
    *   *Impact*: Origin load reduces by 99.99%.

---

## 10. Principal Extension: AI-Based Bandwidth Estimation 🧠

Traditional TCP congestion control (AIMD) is too reactive for real-time video. It cuts bitrate *after* packet loss occurs.

### 10.1 Kalman Filter / RL Model
*   **Input**: `Packet Arrival Time`, `Inter-packet Delay`, `Signal Strength (RSSI)`.
*   **Model**: A lightweight **Kalman Filter** running on the Robot.
*   **Output**: **Predicted Bandwidth** for the *next* second.
*   **Action**:
    *   Pre-emptively drop video quality *before* the car enters the tunnel.
    *   *Result*: Zero packet loss, Zero buffering, just lower visual quality during the crunch.

---

## 6. Summary for the Interview

1.  **Differentiate the Customer**: "Are we building Zoom (WebRTC) or Netflix (HLS)?" -> "For Waymo, we need both."
2.  **Network Physics**: Mention **UDP vs TCP**. "TCP retransmits (latency), UDP drops (glitch). For Safety, we prefer UDP."
3.  **Cost**: "Transcoding is expensive. Only transcode streams that are actively being viewed."
