# System Design: Autonomous Vehicle Platform (Waymo Scale)

This document outlines the architecture for a massive-scale autonomous vehicle (AV) platform, inspired by Waymo's engineering blogs and industry standards.

**Scope**:
1.  **SimulationCity**: 25,000+ concurrent virtual vehicles.
2.  **Data Pipeline**: Processing 1GB+/s raw sensor data per vehicle.
3.  **Fleet Management**: Robotaxi dispatch and operations.

---

## 1. Global Architecture Overview

The system is divided into three major pillars:
1.  **The Edge (The Vehicle)**: High-performance on-board compute, sensor fusion, safety-critical decision making.
2.  **The Core (Data & Simulation)**: Model training, scenario replay, validation (SimulationCity).
3.  **The Fleet (Operations)**: Dispatch, routing, remote assistance, and V2X.

---

## 2. "SimulationCity": Massive Scale Simulation 🏙️

Simulation is the "compiler" for AV software. Before code reaches a car, it must drive millions of virtual miles.

### 2.1 Scale Requirements
*   **Throughput**: 25,000 concurrent simulations.
*   **Daily Volume**: 8-10 million virtual miles/day.
*   **Types**:
    *   **Log Replay**: Verifying new code against historical "disengagements" (exact replay).
    *   **Log Fuzzing**: Taking a real scenario and altering parameters (pedestrian steps out 1s earlier).
    *   **Synthetic**: Procedurally generated worlds (Matrix testing).

### 2.2 Architecture: "The Matrix"

We avoid a monolithic world server. Instead, we use a **Job-Based Parallelism** model running on a massive Kubernetes/Borg cluster.

```mermaid
graph TD
    subgraph "Scenario Database"
        Logs[("Real Drive Logs")]
        Synth[("Synthetic Configs")]
    end

    subgraph "Orchestrator"
        JobQ["Job Queue (Kafka)"]
        Scheduler[Simulation Scheduler]
    end

    subgraph "Simulation Workers (25k Pods)"
        Worker1[Sim Instance 1]
        Worker2[Sim Instance 2]
        Worker3[Sim Instance N]
    end
    
    subgraph "Results"
        Metrics[Metrics Aggregator]
        Failures[Failure Report]
    end

    Logs --> Scheduler
    Synth --> Scheduler
    Scheduler --> JobQ
    JobQ --> Worker1
    JobQ --> Worker2
    Worker1 --> Metrics
    Worker1 --> Failures
```

### 2.3 Determinism & Time
*   **Deterministic Simulation**: Identical inputs must yield identical outputs, bit-for-bit.
    *   *Mechanism*: Abstract "System Time" to "Tick Count".
    *   *Physics*: Use fixed-point math or consistent floating-point flags to avoid OS/Arch differences.
*   **Step-Locking**: The "World" pauses until the "Car Software" returns a decision for the current tick. This allows the car software to run slower than real-time (debug mode) or faster (cloud hyperscaling).

---

## 3. Real-Time Sensor Data Pipeline 📡

Vehicles generate massive data (Lidar point clouds, 4k Cameras, Radar). Uploading 1GB/s via LTE/5G is impossible & cost-prohibitive.

### 3.1 Strategy: Smart Upload (Principal View)
We don't upload everything. 1GB/s is too expensive.
1.  **Standard Stream (QUIC/HTTP3)**: Telemetry (Location, Speed, Battery) - `KB/s`. Uses **Connection Migration** to survive 5G tower handovers.
2.  **Event-Triggered (Multipath TCP)**: Critical events (Crash, Disengagement).
3.  **Interestingness Filter (Edge ML)**: On-board model scores scenes. Only high-entropy data (e.g., "Construction Worker holding Stop Sign") is uploaded via WiFi at the depot.

...

### 4.2 Dispatch Algorithm
Goal: Minimize global wait time.
*   **Algorithm**: **Bipartite Matching** (Hungarian Algorithm) with `Min-Cost Max-Flow`.
*   **Batching**: Wait 5s to gather requests, then optimize globally.

---

## 7. Deep Dive: Safety Case Validation (ISO 26262) 🛡️

We don't just "test" the code; we validate the **Safety Monitor**.

### 7.1 The "Doer-Checker" Architecture
In safety-critical systems, we use a redundant path.
*   **The Doer (ML)**: Uses Deep Learning to drive (Complex, Probabilistic, "Black Box").
*   **The Checker (Rule-Based)**: Uses simple physics to validate safety (Simple, Deterministic, "White Box").
    *   *Rule*: `If Distance < BrakingDistance THEN EmergencyStop`.
*   **Principal Insight**: The Checker runs on a **separate core** or even a separate chip (ASIL-D compliant). If the ML crashes effectively, the Checker takes over.

## 8. Principal Extension: Human Factors in Remote Ops 🧠

Remote Assistance (RA) is not just video streaming; it's a **Cognitive Consistency** problem.

### 8.1 The "Handoff" Risk
*   **Problem**: A human operator staring at a screen for 8 hours loses focus (Vigilance Decrement). Scaling up 1000 cars means operators endure "Boredom" punctuated by "Terror".
*   **Solution**: **Task Routing & Context Restore**.
    1.  The system pre-fetches the context (Map, Route, 30s video buffer) *before* alerting the human.
    2.  The UI visualizes the *Simulated Prediction* overlay: "The car thinks this person is a statue. Confirm?"
    3.  **Action**: The human confirms/rejects the *prediction*, rather than grabbing the steering wheel (Joystick control is too high latency/risk).

---

## 9. The "Grand Unified" Schema 🔗

How the entire platform links together across services.

```mermaid
erDiagram
    VEHICLE ||--o{ DRIVE_LOG : produces
    DRIVE_LOG ||--o{ SCENARIO : generates
    SCENARIO ||--o{ SIM_JOB : triggers
    SIM_JOB }|--|| SIM_RESULT : yields
    
    VEHICLE {
        string vin
        string software_version
        string h3_location
    }
    
    DRIVE_LOG {
        uuid log_id
        string s3_path_lidar
        map tags
    }
    
    SIM_RESULT {
        boolean passed
        float min_distance_buffer
        json safety_violations
    }
```

---

## 6. Core API & Data Models 💻

### 6.1 Fleet Management (gRPC)
The command center's interface to the robot.

```protobuf
service FleetManager {
  // Dispatcher -> Car
  rpc AssignRoute(RouteRequest) returns (Ack);
  
  // Car -> Dispatcher (1Hz Heartbeat)
  rpc UpdateStatus(CarStatus) returns (Ack);
}

message RouteRequest {
  string route_id = 1;
  repeated LatLng waypoints = 2;
  // Principal Detail: Soft constraints for "Pick up point"
  // allowing the car to choose the safest pull-over spot near the pin.
  LatLng pickup_zone_center = 3;
  double pickup_radius_meters = 4;
}

message CarStatus {
  string id = 1;
  BatteryState battery = 2;
  PasengerState passenger = 3; // EMPTY, PICKING_UP, ON_TRIP
  Location current_loc = 4;
}
```

### 6.2 Global Fleet Schema (Spanner/CockroachDB)
We need a horizontally scalable SQL DB for consistent global state.

```sql
CREATE TABLE vehicles (
    vehicle_id string PRIMARY KEY,
    h3_cell_id string, -- Geospatial Index
    status string, -- 'AVAILABLE', 'BUSY', 'CHARGING', 'MAINTENANCE'
    last_heartbeat timestamp,
    software_version string,
    
    -- Hardware Constraints
    sensor_health_score float,
    cleaning_required boolean
) INTERLEAVE IN PARENT (regions);
```

### 4.3 Remote Assistance (RA)
*   **Tech**: **WebRTC** (UDP).
*   **Why**: Ultra-low latency (<200ms) is critical. We prefer "glitchy" live video over "perfect" delayed video.
*   **Protocol**: State-of-the-art **AV1** codec for high compression on uplink.

...

### 5.2 Ghost Objects (Perception validation)
In simulation, we project "Ghost Objects" into the raw sensor feed.
*   **Injection**: Modifying Lidar point clouds to insert a fake pedestrian.
*   **Test**: Does the real perception stack detect it?

### 5.3 Cost Optimization (The "Principal" Check)
*   **Compute**: Use **Spot Instances** for nightly simulation regression (80% cheaper).
*   **Storage**: Move raw logs to **Glacier Deep Archive** after 48h unless tagged "Interesting" by the Edge ML filter.

