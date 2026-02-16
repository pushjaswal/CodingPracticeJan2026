# System Design: Real-Time Robotics Data Upload Platform

**Level**: Principal Engineer / Staff+
**Scope**: Designing a robust, cost-effective, and low-latency pipeline to egress massive sensor data (LiDAR, Cameras, Telemetry) from mobile robots (AVs, Drones, Warehouse Bots) to the Cloud.

---

## 1. Requirements & Constraints (The "Principal" View)

At this level, we look beyond "functional" requirements to "operational excellence" and "physics".

### 1.1 The Constraints
*   **Packet Loss & Jitter**: Robots move. 5G/LTE coverage is spotty. Connections *will* drop in tunnels.
*   **Bandwidth Cost**: Uploading 1GB/s over LTE = $10M/month/robot. We cannot upload everything.
*   **Latency vs. Throughput**: Telemetry (Position/Health) needs <100ms latency. Logs need high throughput but can endure latency.
*   **Compute at Edge**: The robot has powerful CPUs/GPUs, but they are busy driving. We have limited budget for compression/encryption.

### 1.2 The Requirements
*   **Multi-Modal**: Support for different data types (Video, Point Clouds, JSON logs, High-freq time series).
*   **QoS / Prioritization**: Safety alerts > Telemetry > ML Samples > Debug Logs.
*   **Resiliency**: Zero data loss for "Critical" tier. Best effort for "Debug" tier if disk fills up.
*   **Security**: mTLS authentication. Zero Trust - Robot is in an untrusted physical environment.

---

## 2. Architecture: The "Smart Edge" 🧠

The naive approach (Robot -> HTTP POST -> Cloud) fails at scale. We design an **Intelligent Edge Gateway**.

```mermaid
graph LR
    subgraph "Robot (Edge)"
        Sensors --> Buffer[Ring Buffers]
        Buffer --> Selector["Importance Selector (ML)"]
        Selector --> PriorityQ[Priority Queue]
        PriorityQ --> Uploader["Smart Uploader (QUIC/HTTP3)"]
    end
    
    subgraph "Network"
        Uploader -.->|"5G/LTE (Expensive)"| CellTower
        Uploader -.->|"WiFi (Cheap)"| DepotWiFi
    end
    
    subgraph "Cloud (Ingestion)"
        CellTower --> EdgePoP[Cloud Edge PoP]
        DepotWiFi --> BulkIngest[Bulk Ingestion]
        EdgePoP --> Kafka[Real-Time Stream]
        BulkIngest --> S3[Data Lake]
    end
```

### 2.1 The "Smarter" Upload Decision Matrix
We implement a **Policy Engine** on the robot.

| Data Type | Priority | Protocol | Trigger | Retention |
| :--- | :--- | :--- | :--- | :--- |
| **Critical Alert** (Collision, Disengagement) | P0 (Critical) | **Multipath UDP/QUIC** | Immediate | Forever |
| **Telemetry** (GPS, Battery) | P1 (High) | MQTT / gRPC | 10Hz Broadcast | 30 Days |
| **Interesting Scenarios** (Ghost Object) | P2 (Medium) | HTTPS (Resumable) | ML Trigger | 1 Year |
| **Raw Logs** (Continuous Recording) | P3 (Low) | **Sneakernet (Physical)** / WiFi | Docking | 7 Days (Rolling) |

> **Principal Insight #1: Data Graves**. Most data is never looked at. We use **Active Learning** (an on-board ML model) to score data "interestingness". Only upload the top 1% of interesting events over LTE.

---

## 3. The Protocol Stack Cost/Benefit 🌐

### 3.1 Why TCP is bad for Robots
TCP suffers from **Head-of-Line (HoL) Blocking**. If packet 1 is lost, packet 2 waits, even if packet 2 is urgent. On a moving 5G connection, this causes massive latency spikes.

### 3.2 The Solution: HTTP/3 (QUIC)
*   **UDP-based**: Eliminates Head-of-Line blocking. Packet loss in the "Video Stream" does not delay the "Control Command" stream.
*   **Connection Migration (The "Network Switch" Superpower)**:
    *   *Problem*: In TCP, a connection is bound to IP. Switching from WiFi to 5G changes IP -> Kills Connection -> 3s Reconnect Penalty.
    *   *Solution*: QUIC uses a **Connection ID (UUID)**. When the robot switches networks, it sends a packet saying "I'm still Connection ID 123", and the server seamlessly continues. No handshake required.
*   **0-RTT Handshake (The "Tunnel" Recovery)**:
    *   *Problem*: When exiting a tunnel, a standard connection wastes time handshaking (Hello -> Key Exchange -> ACK -> Data).
    *   *Solution*: The robot "remembers" the previous session keys. The **very first packet** it sends upon finding signal contains encrypted sensor data. Zero waiting.

### 3.3 Protocol Selection: The Video Strategy 🎥
*   **Control/Telemetry**: `gRPC` over `HTTP/3` (Binary, efficient, typed).
*   **Case A: Remote Assistance (WebRTC)**
    *   *Goal*: Real-time human control (Latency < 200ms).
    *   *Tech*: **WebRTC (UDP)**. It abandons lost frames ("glitching") to keep the video current.
    *   *Why*: If the safety driver sees the robot 2 seconds in the past, they cannot stop a collision.
*   **Case B: Fleet Monitoring / Playback (HLS/DASH)**
    *   *Goal*: High-quality review (Latency ~5-10s acceptable).
    *   *Tech*: **HLS/DASH (HTTP)**. Video is chopped into 2-second chunks. The client downloads chunks in sequence.
    *   *Why*: **ABR (Adaptive Bitrate)**. If the signal is weak, HLS automatically downgrades quality (1080p -> 480p) to prevent buffering. It prioritizes *completeness* over speed.

---

## 4. Cloud Ingestion Architecture ☁️

Handling 100k robots is a "Thundering Herd" problem.

```mermaid
graph TD
    subgraph "Global Ingestion Layer"
        LB["Global Global Load Balancer (Anycast IP)"]
        PoP["Edge Proxies (Envoy)"]
    end
    
    subgraph "Processing"
        Auth[mTLS Terminator & Rate Limiter]
        Router[Stream Router]
    end
    
    subgraph "Storage Tiers"
        Hot["Kafka (Hot Path)"]
        Warm["TimescaleDB (Telemetry)"]
        Cold["S3 / Iceberg (Data Lake)"]
    end
    
    LB --> PoP
    PoP --> Auth
    Auth --> Router
    Router -->|"Alerts"| Hot
    Router -->|"Telemetry"| Warm
    Router -->|"Blobs"| Cold
```

### 4.1 Principal Insight #2: Backpressure & Load Shedding
When a regional outage happens, robots will retry. This causes a retry storm.
*   **Solution**: Implementing **Jittered Exponential Backoff** on the client.
*   **Load Shedding**: The server sends a `429 Too Many Requests` with a header `X-Retry-After: <calculated_time>`. The server can command robots to "Stop sending P2/P3 data" globally during incidents to preserve bandwith for P0 (Safety).

---

## 5. Security & Trust 🛡️

### 5.1 Mutual TLS (mTLS) via TPM
*   Every robot has a **Hardware Root of Trust** (TPM/Secure Enclave).
*   Private keys are generated inside the TPM and never leave.
*   Access tokens are short-lived (1 hour).

### 5.2 Data Privacy (GDPR/CCPA)
*   **On-Device Blurring**: Faces and license plates are blurred **before** upload using a lightweight segmentation model. This limits liability if the cloud bucket leaks.

---

## 6. Observability at Scale 🔭

How do we know if the "Data Upload System" is working?
*   **Metric**: "Time-to-Glass" (Latency from Real-Event to Engineer-Screen).
*   **Metric**: "Data Freshness".
*   **Distributed Tracing**: Trace ID generated at the Robot Sensor (`span_id: sensor_read`) flows through `Robot_OS` -> `Network` -> `Ingestion` -> `DB`.

## 7. Cost Optimization Strategy 💰

| Strategy | Impact |
| :--- | :--- |
| **Deduplication** | Don't upload the same map data twice. Hash blocks before sending. |
| **Delta Compression** | Only send changes in telemetry, not full state snapshots. |
| **WiFi Offloading** | Buffer P2/P3 data to disk until a known "Trusted WiFi" SSID is seen (Geofenced). |
| **Tiered Storage** | Unaccessed S3 blobs move to Glacier Instant Retrieval after 24h. |

---

## 8. Core API & Data Models 💻

### 8.1 Ingestion Service (gRPC/QUIC)
The primary entry point for the robot fleet.

```protobuf
service IngestionGateway {
  // 1. High Velocity Telemetry Stream (Unreliable/UDP)
  rpc StreamTelemetry(stream TelemetryBatch) returns (Ack);
  
  // 2. High Reliability Alert (Reliable/QUIC)
  rpc UploadAlert(AlertEvent) returns (UploadTicket);
  
  // 3. Blob Upload Negotiation (for WiFi offload)
  rpc InitiateBlobUpload(BlobMetadata) returns (SignedUrl);
}

message TelemetryBatch {
  string robot_id = 1;
  int64 timestamp_ms = 2;
  // Compact binary packing of GPS + IMU + Battery + Speed
  bytes compressed_state = 3; 
}
```

### 8.2 Sensor Log Schema (Parquet/Iceberg)
Stored in the Data Lake for ML training.

```sql
-- Partitioned by day and h3_cell for fast spatial queries
CREATE TABLE sensor_logs (
    log_id uuid,
    robot_id string,
    event_timestamp timestamp,
    upload_tier string, -- 'P0', 'P1', 'P2'
    h3_geo_index string,
    
    -- References to BLOB storage
    lidar_pcd_path string,
    camera_front_path string,
    
    -- Metadata tags
    scene_tags map<string, float>, -- {'construction': 0.95, 'rain': 0.8}
) PARTITIONED BY (day(event_timestamp), h3_geo_index);
```

---

---

## 9. Deep Dive: Edge QoS & Buffer Management 🚦

How do we ensure "Low Priority" logs don't starve "High Priority" alerts, while also preventing "Buffer Bloat"?

### 9.1 Priority Queuing Logic (Weighted Fair Queuing)
We use a **Hierarchical Token Bucket (HTB)**.
*   **P0 (Safety)**: Reserved 20% bandwidth. Highest Priority.
*   **P1 (Telemetry)**: Reserved 10% bandwidth.
*   **P2 (Bulk)**: Borrows remaining bandwidth.
*   **Anti-Starvation**: If P2 is starved for > 10 minutes, we temporarily promote a batch of P2 packets to P1 to flush the buffer (preventing TCP timeouts).

### 9.2 Buffer Eviction Policy (The Drop Head vs Tail)
When the disk buffer fills up (e.g., in a tunnel for 1 hour):
*   **P0/P1**: Never drop. Overwrite oldest P2/P3.
*   **P2 (Ghost Objects)**: **Drop Tail** (Keep the oldest, drop new ones? No).
    *   *Strategy*: **Semantic Dropping**. Drop frames with low "Importance Scores" first.
*   **P3 (Raw Logs)**: **Drop Oldest** (Ring Buffer). The most recent 30 seconds are always more valuable than 1 hour ago.

---

## 10. Principal Extension: Edge ML & Federated Learning 🤖

### 10.1 The Model Update Pipeline (OTA)
The "Importance Selector" model needs to be updated weekly.
1.  **Shadow Mode**: New model version `v2.0` is pushed to the robot. It runs on the same inputs but *does not* control the upload.
2.  **Telemetry Compare**: We upload the classification results of `v1.0` vs `v2.0` (tiny JSON).
3.  **Validation**: If `v2.0` precision > `v1.0`, we flip the switch via a config flag.

### 10.2 Federated Learning (Privacy-First Training)
*   **Problem**: We can't upload all images of people in crosswalks due to GDPR.
*   **Solution**: **Federated Learning**.
    1.  The Cloud sends a "Global Model" to the robot.
    2.  The Robot trains (fine-tunes) the model *locally* on its encrypted SSD using raw images.
    3.  The Robot computes the **Gradient Updates** (Mathematical delta).
    4.  The Robot uploads *only* the Gradients (KB) to the cloud.
    5.  **Secure Aggregation**: The Cloud averages gradients from 1,000 robots to improve the Global Model.
    *   *Result*: The model learns to recognize "London Pedestrians" without a single image of a Londoner leaving the car.

---

## 11. Summary
This design prioritizes **Traffic Engineering** and **Cost Control** over simple connectivity. By leveraging **QUIC**, **Edge ML**, and **Traffic Shaping**, we ensure safety-critical data always arrives while managing the budget of a massive fleet.
