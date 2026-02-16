# System Design Interview Guide: YouTube (Video Streaming) 📺

This guide covers the design of a **Large-Scale Video Streaming Platform**.
This is a "Heavy Blob & Async Processing" problem.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Upload**: Creators upload raw video files (MOV, MP4, 4K).
*   **Processing**: System transcodes video into multiple formats/resolutions.
*   **Streaming**: Viewers watch videos with **Adaptive Bitrate** (quality changes based on internet speed).
*   **Search/Discovery**: Personalized home feed (Out of Scope for this specific doc, but acknowledged).

### Non-Functional Requirements
*   **Latency**: Playback starts < 200ms.
*   **Throughput**: 1PB+ uploaded per day.
*   **Reliability**: 0% data loss on uploads.
*   **Consistency**: Metadata (Title) can be eventually consistent. View counts can be approximate.

---

## 2. API Design 🔌

### A. Initiate Upload (Presigned URL)
*   **Endpoint**: `POST /v1/uploads`
*   **Request**: `{"filename": "video.mov", "size_bytes": 104857600}`
*   **Response**:
    ```json
    {
      "upload_url": "https://s3.aws.com/bucket/key?signature=abc...",
      "upload_id": "up_123"
    }
    ```

### B. Get Video Playback Info
*   **Endpoint**: `GET /v1/videos/{video_id}`
*   **Response**:
    ```json
    {
      "title": "My Cat Video",
      "manifest_url": "https://cdn.youtube.com/hls/video_123.m3u8",
      "resolutions": ["360p", "720p", "1080p"]
    }
    ```

### C. Record View (Heartbeat)
*   **Endpoint**: `POST /v1/analytics/views`
*   **Request**: `{"video_id": "vid_123", "duration_watched_sec": 10}`
*   **Note**: This is a fire-and-forget pixel.

---

## 3. High-Level Architecture

### Diagram
```mermaid
graph TD
    subgraph "Clients"
        Creator[Creator App]
        Viewer[Viewer App]
    end
    
    subgraph "Edge / CDN"
        LB[Load Balancer]
        EdgeCache["CDN Edge - Tier 1"]
        OriginCache["CDN Origin - Tier 2"]
    end
    
    subgraph "Upload & Processing Plane"
        UploadSvc[Upload Service]
        Originals[("S3 - Originals")]
        
        subgraph "DAG Workflow"
            Validator[Content ID / Validation]
            Chunker[Chunker - GOP Split]
            Q[Task Queue]
            Worker_A[Worker - 1080p]
            Worker_B[Worker - 360p]
            Merger[Manifest Merger]
        end
        
        Processed[("S3 - HLS / DASH")]
    end
    
    subgraph "Metadata & Counting Plane"
        VideoSvc[Video Service]
        AnalyticsSvc[Analytics Service]
        Cache[Redis - Metadata Cache]
        MetaDB[("Metadata DB - Spanner")]
        Kafka[["Kafka - View Events"]]
        Flink[Flink - Batch Processor]
    end

    %% Upload Flow (Presigned URL Pattern)
    Creator -->|"1. Request Upload URL"| UploadSvc
    UploadSvc -.->|"2. Return Presigned URL"| Creator
    Creator ==>|"3. Upload Video (Direct)"| Originals
    Originals -.->|"4. S3 Event (PutObject)"| Validator
    Validator -->|"Valid"| Chunker
    Chunker -->|"5. Split"| Q
    Q -->|"6a. Transcode"| Worker_A
    Q -->|"6b. Transcode"| Worker_B
    Worker_A -->|"7. Chunk Done"| Merger
    Worker_B -->|"7. Chunk Done"| Merger
    Merger -->|"8. Save Manifest"| Processed
    
    %% Streaming Flow
    Viewer -.->|"10. Stream"| EdgeCache
    EdgeCache -.->|"11. Miss"| OriginCache
    OriginCache -.->|"12. Miss"| Processed
    
    %% Metadata Flow (Read)
    Viewer -->|"8. Get Video Info"| LB
    LB --> VideoSvc
    VideoSvc -->|"9a. Check Cache"| Cache
    Cache -.->|"Hit"| VideoSvc
    VideoSvc -->|"9b. DB Read"| MetaDB
    
    %% View Count Flow (Async Write)
    Viewer -.->|"Pixel / Heartbeat"| AnalyticsSvc
    AnalyticsSvc -->|"Event"| Kafka
    Kafka -->|"Agg"| Flink
    Flink -->|"Batch Update"| MetaDB
```

---

## 3. Deep Dive: Transcoding Pipeline (The DAG) 🎞️
*   **Problem**: Raw 4K `.mov` files are too big (50GB) and wrong format for browsers.
*   **Goal**: Create optimized chunks for 360p, 720p, 1080p, 4K.
*   **Workflow**:
    1.  **Validation**: Check file integrity / Content ID (Copyright).
    2.  **Chunking**: Split big video into small chunks (GOP - Group of Pictures).
    3.  **Parallel Transcode**:
        *   Worker A: Transcodes Chunk 1 to 1080p.
        *   Worker B: Transcodes Chunk 1 to 360p.
    4.  **Merge**: Stitch chunks back together (if MP4) or generate Manifest (if HLS).
*   **Technology**: **FFmpeg** running on Spot Instances (cheap GPU/CPU).

---

## 4. Deep Dive: Adaptive Bitrate Streaming (HLS/DASH) 📶
*   **Protocol**: HTTP Live Streaming (HLS) or DASH.
*   **How it works**:
    *   Video is not 1 file. It is 1000 tiny files (`.ts` segments), each 4-10 seconds long.
    *   A **Manifest File** (`.m3u8`) lists all the chunks and available logic.
*   **Adaptive Logic**:
    *   Player downloads chunk 1 at **1080p**.
    *   Player detects network dropped to 3G.
    *   Player downloads chunk 2 at **360p**.
    *   *Result*: Video never buffers, just gets pixelated.

---

## 5. Deep Dive: CDN Strategy & Optimization 🌍
*   **Tiered Caching**:
    *   **Tier 1 (ISP Edge)**: Very close to user. Small capacity. Holds "Viral" content.
    *   **Tier 2 (Regional)**: Large capacity. Holds "Popular" content.
    *   **Tier 3 (Origin)**: S3. Holds "Everything" (Long Tail).
*   **Cost Optimization**:
    *   For "Cold" videos (unwatched in 1 year), move Original to **Glacier** (Cold Storage).
    *   Delete unnecessary resolutions (keep 4K, delete 1440p) if effectively unused.

---

## 6. Deep Dive: Metadata Scaling (The "Gangnam Style" Problem) 📈
*   **Problem**: A video gets 1M views/minute. Incrementing SQL row locks database.
*   **Solution**: **Sharded Counters / Write-Behind**.
    1.  **Edge**: Viewer sends "+1 View" pixel.
    2.  **Aggregation**: Log to Kafka.
    3.  **Stream Processor**: Flink sums counts every 10 seconds.
    4.  **Write**: Update DB once per batch. `UPDATE videos SET views = views + 5000`.
*   **Database**:
    *   **Read-Heavy**: Cassandra or Google Spanner (High Availability).

---

## 7. Deep Dive: Why Spanner? (Global Consistency) 🌐
*   **The Problem**: YouTube is a global app.
    *   User A uploads a video in **Tokyo**.
    *   User B searches for it in **New York** 1 second later.
    *   With **MySQL** (Master-Slave), replica lag might cause 404s.
    *   With **Cassandra** (Eventual Consistency), you get "Ghost Writes".
*   **The Spanner Advantage (TrueTime)**:
    *   **Global Synchronous Replication**: Data is committed to Paxos groups across continents.
    *   **External Consistency**: If Transaction A finishes before Transaction B starts, *everyone* globally sees A first.
    *   **Why it matters for YouTube**:
        1.  **Monetization/Rights**: You cannot allow a blocked video to be viewable "eventually". It must be blocked *now* globally.
        2.  **Horizontal Scale**: Youtube Metadata > 100 Petabytes. Spanner shards automatically.
    *   *Alternative*: **Cassandra** is a valid answer for "Generic Video App" (lower latency, eventual consistency), but Spanner is the "Google Answer".
```
