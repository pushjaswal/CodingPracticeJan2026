# System Design: Taxi Image Collection System (1000 Vehicles)

**Scope**: Design a system to collect street-view or training data from a fleet of 1,000 taxis equipped with cameras.

---

## 1. Requirements & Back-of-the-Envelope 🧮

### 1.1 The Math (The "Why" it's hard)
*   **Fleet**: 1,000 Taxis.
*   **Cameras**: 4 per car (Front, Back, Left, Right). 4K Resolution (8MB per image).
*   **Capture Rate**: 1 Frame per Second (1 FPS).
*   **Raw Data**:
    *   1 taxi = 4 cams * 8MB * 1 FPS = 32 MB/s.
    *   1 taxi (8 hours) = 32 MB/s * 28,000s ≈ **1 TB per day**.
    *   **Fleet Total**: 1,000 TB (1 Petabyte) per day.
*   **Constraint**:
    *   Lte Data Cost: $5/GB.
    *   Cost to upload 1 PB via LTE: **$5 Million/Day**. (Bankrupt in a week).

### 1.2 The Core Problem
We **cannot** upload in real-time. This is a "Bandwidth Management" and "Sneakernet" problem.

---

## 2. High-Level Strategy: "The 3-Tier Upload" 📶

We categorize data into three buckets with different valid upload paths.

| Tier | Description | Protocol/Medium | Latency |
| :--- | :--- | :--- | :--- |
| **P0: Safety** | Crash detected, Panic button. | **LTE/5G (MQTT)** | < 5s |
| **P1: Mapping** | Detected new road sign, road closure. | **WiFi (Managed Hotspot)** | Hours (End of Shift) |
| **P2: Bulk Data** | Raw 4K images for training. | **SSD Swapping (Physical)** | Days / Weekly |

---

## 3. Hardware Architecture (Edge) 🚗

The Taxi needs an **Edge Compute Box** (e.g., Nvidia Jetson or Raspberry Pi + TPU).

### 3.1 On-board Storage
*   **Buffer**: 2TB NVMe SSD per car.
    *   Holds ~16 hours of raw driving data (Rolling buffer).
*   **Encryption**: Disk is LUKS encrypted. If the taxi is stolen, data is illegible.

### 3.2 Edge Processing Pipeline
1.  **Capture**: Cameras write to Ring Buffer (RAM).
2.  **Filter (ML)**: "Is this frame useful?"
    *   *Dedup*: "We already have this street." -> Drop.
    *   *Quality*: "Image is blurry/dark." -> Drop.
    *   *Privacy*: Detect Faces/License Plates -> **Blur on Device**. (Critical for GDPR).
3.  **Write**: Save blurred, useful image to SSD.

---

## 4. Data Ingestion Architecture

### 4.1 The "Depot WiFi" Station
When the taxi returns to the hub/garage:
1.  **Handshake**: Taxi connects to "Secure_Depot_WiFi" (WPA3-Enterprise).
2.  **High-Speed Sync**:
    *   Uses **Rsync** or **QUIC** over local LAN.
    *   Throughput: WiFi 6E can do ~1Gbps (125 MB/s).
    *   Time to offload 100GB: ~15 minutes.
    *   *Bottleneck*: If 100 taxis return at 5pm, the WiFi will crash.

### 4.2 The "SSD Swap" Station (For Bulk Training)
For deep learning, we need the raw Petabytes. WiFi isn't enough.
1.  **Physical Operation**: Driver ends shift. Technician swaps the external SSD cartridge (like existing Taxi DVRs).
2.  **Ingestion Server**: Rack of servers in the garage reads SSDs -> Uploads to AWS Snowball or Direct Connect line.

---

## 5. Cloud Infrastructure ☁️

```mermaid
graph TD
    subgraph "Ingestion Sources"
        LTE["LTE (Alerts Only)"]
        WiFi["Depot WiFi (Metadata)"]
        Physical["SSD Station (Raw Images)"]
    end

    subgraph "Processing Pipeline"
        MetadataDB[("Metadata DB - PostGIS")]
        DataLake[("S3 - Raw Images")]
        
        Dedup[Deduplication Service]
        Anonymizer["Cloud Anonymizer (Second Pass)"]
    end

    Physical --> DataLake
    WiFi --> Dedup
    Dedup --> MetadataDB
    
    LTE --> MetadataDB
    
    DataLake --> Anonymizer
    Anonymizer -->|"Cleaned Images"| TrainingSet[Training Dataset]
```

### 5.1 Deduplication (Geospatial)
*   **H3 Indexing**: We check `MapDB`.
*   *Query*: "Do we have a recent image of H3 Cell `8928308280fffff`?"
    *   If **Yes**: Instruct Taxi "Delete data for this cell".
    *   *Result*: Drastic storage reduction (90% drop).

---

---

## 7. Deep Dive: Privacy & Anonymization Pipeline 🕵️

GDPR enforces "Privacy by Design". We cannot store raw faces even on the encrypted SSD.

### 7.1 The On-Device Scrubbing
*   **Model**: Lightweight `RetinaFace` (MobileNet backbone) optimized for Edge TPU.
*   **Latency Budget**: 100ms per frame.
*   **Logic**:
    1.  Detect Bounding Boxes (Faces, License Plates).
    2.  Expand Box by 20% (Safety Margin).
    3.  Apply **Gaussian Blur** (Sigma=15).
    4.  ** irreversible**: Once blurred, the raw pixels are overwritten in RAM.
*   **Failure Mode**: If the ML model crashes or confidence is low, **DROP the frame**. Better to lose data than leak privacy.

## 8. Deep Dive: Geospatial Indexing (Why H3?) 🗺️

We need to answer: *"Do we have coverge of Main St?"* efficiently.

### 8.1 H3 (Hexagons) vs S2 (Rectangles)
*   **Choice**: **Uber's H3**.
*   **Reason**:
    *   **Uniform Area**: All hexagons are roughly the same size. S2 cells distort near poles.
    *   **Neighbors**: Every hexagon has exactly 6 neighbors. Simplifies "Radius" queries.
*   **Deduplication Logic**:
    *   Taxi generates `H3_Index(Res=10)` (approx 66m edge).
    *   Checks local Bloom Filter: "Has this H3 been mapped today?"
    *   If `False` -> Record.

---

## 9. Principal Extension: Incentive Compatibility (Game Theory) 🎲

How do we get taxis to go to "Boring Suburbs" instead of just the Airport?

### 9.1 Dynamic Bounties
*   **Concept**: We treat data collection like a "Surge Pricing" map.
*   **Mechanism**:
    *   Map Cells are colored: **Red** (Saturated, $0 payout), **Green** (Empty, $5 payout).
    *   Driver App Overlay: Shows "Green Zones" nearby.
*   **Impact**: Self-organizes the fleet to cover the long-tail of the city map without centralized dispatch commands.

---

### 7.1 Ingestion Handshake (gRPC - WiFi)
When the taxi enters the depot.

```protobuf
service OffloadManager {
  // Taxi announces what it has on SSD
  rpc Handshake(Manifest) returns (OffloadInstructions);
  
  // Taxi uploads small P1 data over WiFi
  rpc UploadMeta(stream MetaBatch) returns (Ack);
}

message Manifest {
  string taxi_id = 1;
  int64 storage_used_bytes = 2;
  repeated string h3_cells_covered = 3;
}

message OffloadInstructions {
  bool should_wipe_disk = 1; // "We have enough data, format the drive"
  bool requires_physical_swap = 2; // "Disk full, please seek technician"
}
```

### 7.2 Image Metadata Schema (PostGIS)
The index for quickly finding "Images of Golden Gate Bridge".

```sql
CREATE TABLE image_metadata (
    image_id uuid PRIMARY KEY,
    taxi_id text,
    capture_time timestamp,
    
    -- Geospatial Point
    location geometry(Point, 4326),
    heading double, -- 0-360 degrees
    
    -- Status
    storage_tier text, -- 'SSD_Physical', 'S3_Glacier'
    privacy_scrubbed boolean,
    
    -- Quality Score (computed at edge)
    sharpness_score float,
    occlusion_percent float
);

-- Fast lookup: "Find images near [lat, lng]"
CREATE INDEX idx_geo ON image_metadata USING GIST (location);
```

---

## 8. Summary for the Interview

To nail this design:
1.  **Start with the Cost**: Prove via math that LTE is impossible. "I calculated $5M/day, so we must use physical media or WiFi."
2.  **Privacy First**: "I would blur faces on the car, not in the cloud, to minimize liability."
3.  **Smart Caching**: "We don't just record; we check if the map is already updated."
