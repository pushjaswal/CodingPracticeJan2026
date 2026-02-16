# System Design: Telematics & Usage-Based Insurance (DriveEasy) 🚗📱

**Level**: Principal Engineer / Engineering Manager
**Scope**: Design the backend for "DriveEasy" – ingesting sensor data from 10M mobile phones to calculate personalized insurance premiums and detect accidents.

---

## 1. Requirements & Constraints 📉

### 1.1 Functional Requirements
*   **Trip Recording**: Auto-start/stop recording based on movement.
*   **Scoring**: Calculate scores for Braking, Acceleration, Phone Usage, and Speeding.
*   **Trip Classification**: Distinguish "Driver" vs "Passenger" vs "Train/Bus".
*   **Crash Detection**: Real-time alert if G-force > Threshold (Potential Accident).

### 1.2 Non-Functional Requirements
*   **Privacy**: PII (Location) must be heavily guarded and distinct from Actuarial Data.
*   **Battery Efficiency**: The app cannot drain the user's battery (Batch uploads vs Streaming).
*   **Scale**: 10 Million Users. Peak times (5 PM Commute) = 10x traffic.
*   **Accuracy**: "False Positive" hard braking (phone dropped) kills trust.

---

## 2. Architecture: The Event Pipeline 🌪️

We separate the **Operational Path** (App features) from the **Analytical Path** (Score calculation).

```mermaid
graph TD
    subgraph "Mobile App (SDK)"
        Sensor[GPS/Gyro/Accel] -->|"1. Buffer & Filter"| LocalDB
        LocalDB -->|"2. Batch Upload (15m)"| API[Ingestion Gateway]
        Sensor -->|"3. CRASH DETECTED"| Emergency[Emergency API]
    end

    subgraph "Ingestion Layer"
        API -->|"4. Raw Trips"| Kafka["Kafka: 'raw-telematics'"]
        Emergency -->|"Alert"| OpsCenter[Ops Tool]
    end

    subgraph "Processing Core (Flink/Spark)"
        Kafka --> TripProcessor[Trip Processor]
        TripProcessor -->|"Enrich (Map Matching)"| MapsAPI["Maps API"]
        TripProcessor -->|"Classify (Driver/Passenger)"| ML_Model
        
        TripProcessor -->|"Valid Trip"| RiskEngine[Risk Scoring Engine]
    end

    subgraph "Storage"
        RiskEngine -->|"Hard Brake Event"| EventsDB[("Events DB (Cassandra)")]
        RiskEngine -->|"Daily Score"| UserProfile[("User Profile (Postgres)")]
        TripProcessor -->|"Raw Ways"| DataLake[("S3 (Parquet)")]
    end
```

---

## 3. Deep Dive: Battery & Upload Strategy 🔋

How do we record GPS associated with 10M users without killing their phones?

### 3.1 The "Geofence Wake-up" Pattern
*   **Idle Mode**: App sleeps. OS (iOS/Android) monitors "Significant Location Change".
*   **Active Mode**: Movement detected > 20mph. SDK wakes up, High-Frequency GPS (1Hz) starts.
*   **Upload**: 
    *   *Real-time*: Only for **Crash Detection** (MQTT).
    *   *Batch*: For scoring, upload bundles every 15 minutes or on WiFi. This saves radio power.

### 3.2 Data Compression (Polyline)
*   Raw GPS `(lat, lng, time)` is heavy.
*   We use **Delta Encoding** + **VarInt** (Google Polyline Algorithm) to compress the path by 90% before upload.

---

## 4. Deep Dive: Trip Classification (The ML Challenge) 🧠

"Was I driving, or was I in an Uber?"

### 4.1 Features
*   **sensor_signature**: Phones in pockets vibrate differently than phones in mounts.
*   **bluetooth_connection**: Connected to car audio? -> **High confidence Driver**.
*   **route_matching**: Does the path match a train line? -> **Not Driving**.

### 4.2 The "Human-in-the-Loop" Feedback
*   The App shows: "You drove 15 miles."
*   User clicks: "I was a passenger."
*   **Principal Extension**: This strict label is fed back into the training set (Active Learning) to re-train the `DriverClassifier` model nightly.

---

## 5. Deep Dive: Risk Scoring Engine (Actuarial Logic) 📐

Raw sensor data means nothing. We need a "Score" (0-100).

### 5.1 Map Matching (Snapping)
*   User GPS says `50mph`.
*   Context: Is it a Highway (Limit 65) or School Zone (Limit 15)?
*   **Tech**: We snap the GPS trace to the OSM/Here road network using a Hidden Markov Model (HMM) to determine the *likely* road segment.

### 5.2 The Scoring Formula
$$ Score = 100 - (w_1 \times HardBrakes + w_2 \times PhoneHandling + w_3 \times SpeedingDuration) $$
*   We calculate this **Daily** via a Spark Job consuming the day's validated trips.

---

## 6. Core API & Data Models 💻

### 6.1 Telematics Ingestion (Protobuf)
```protobuf
service TelematicsIngest {
    // Upload a batch of sensor readings
    rpc UploadTrip(TripBatch) returns (Ack);
}

message TripBatch {
    string session_id = 1;
    int64 start_time = 2;
    repeated Waypoint points = 3;
    
    // Metadata for Classification
    bool bluetooth_car_connected = 4;
    DeviceState device_state = 5; // LOCKED, UNLOCKED
}

message Waypoint {
    double lat = 1;
    double lng = 2;
    double speed_mps = 3; // Meters/sec
    repeated SensorEvent events = 4; // HARD_BRAKE, PHONE_PICKUP
}
```

### 6.2 Data Schema (Cassandra - Time Series)
Optimized for "Show me my trips this month".
```sql
CREATE TABLE trips (
    user_id text,
    period_month text, -- YYYY-MM
    trip_id timeuuid,
    
    start_time timestamp,
    end_time timestamp,
    
    score int,
    distance_miles double,
    
    -- Governance
    classification_status text, -- CONFIRMED_DRIVER, FLAGGED_PASSENGER
    
    PRIMARY KEY ((user_id, period_month), start_time)
) WITH CLUSTERING ORDER BY (start_time DESC);
```

---

## 7. Principal Extension: Privacy & Governance 🛡️

Insurance data is regulated.

### 7.1 Separation of Duty
*   **The Problem**: Actuaries need scores. They do NOT need to know you visited a specific oncologist or political rally.
*   **Solution**: **Tokenization**.
    *   **Vault**: Stores `User_ID <-> GPS_Trace`. Accessible ONLY to the App and User.
    *   **Risk Warehouse**: Stores `User_ID <-> Daily_Score`.
    *   The Risk Engine computes the score and *immediately discards* the raw location trace from the warehouse, or stores it in a simplified "Feature Vector" (e.g., "Miles on Highway", not "I-95 South").

---

## 8. Summary for the Interview
1.  **Context is King**: "Speeding isn't just velocity; it's Velocity minus SpeedLimit. We need robust Map Matching."
2.  **Battery**: "I prioritized batch uploads to respect the user's hardware."
3.  **Privacy**: "Separated Location Data from Scoring Data to de-risk the platform."
