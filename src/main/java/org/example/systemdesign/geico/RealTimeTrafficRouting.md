# System Design: Real-Time Traffic Monitoring & Routing 🚦🗺️

**Level**: Principal Engineer / Staff+
**Scope**: Design a system that ingests GPS probes from 10M cars, calculates live traffic speeds, and serves optimal routes with sub-second latency.

---

## 1. Requirements & Constraints 📉

### 1.1 Functional Requirements
*   **Traffic Monitoring**: Calculate average flow speed for every road segment (Edge) in real-time.
*   **Routing**: `GetRoute(A, B)` must return the fastest path considering current traffic.
*   **Incident Detection**: Auto-detect jams/accidents from telemetry.
*   **ETA Prediction**: "You will arrive at 5:30 PM" (considering future traffic).

### 1.2 Non-Functional Requirements
*   **Latency (Routing)**: **< 100ms** for city routes, **< 500ms** for cross-country.
*   **Data Freshness**: Traffic updates should reflect in routing within **2 minutes**.
*   **Scale**: 100 Billion GPS points/day.
*   **Accuracy**: Must distinguish "Stopped at Red Light" vs "Traffic Jam".

---

## 2. Architecture: The Graph Loop 🔁

We model the world as a Directed Graph but process it as a Stream.

```mermaid
graph TD
    subgraph "Data Sources (Probes)"
        Car1["Car (GPS)"] -->|"1. Lat/Lng/Speed"| Ingest["Ingest Gateway (MQTT/HTTP)"]
        Car2["Car (GPS)"] --> Ingest
    end

    subgraph "Stream Processing (Flink)"
        Ingest -->|"2. Raw Stream"| MapMatcher["Map Matching Service"]
        MapMatcher -->|"3. Edge ID + Speed"| Aggregator["Speed Aggregator (Sliding Window)"]
        Aggregator -->|"4. Avg Edge Speed"| TrafficDB[("Traffic Graph (Redis/Memory)")]
    end

    subgraph "Routing Service (C++)"
        TrafficDB -.->|"5. Sync Weights"| RoutingEngine["Routing Engine (Contraction Hierarchies)"]
        User["User App"] -->|"6. GetRoute(A, B)"| RoutingEngine
    end

    subgraph "Prediction Layer"
        Aggregator -->|"Archive"| HistoryDB[("Historical Traffic (BigQuery)")]
        HistoryDB -->|"Train"| GNN["Graph Neural Network"]
        GNN -.->|"7. Predicted Weights"| RoutingEngine
    end
```

---

## 3. Deep Dive: Map Matching (The "Snapping" Problem) 📍

Raw GPS is noisy (±10m error). A point might effectively be "in the river" or on a parallel service road.

### 3.1 Hidden Markov Models (HMM)
*   **Problem**: Simple "Nearest Neighbor" fails specifically at intersections and overpasses.
*   **Solution**: HMM (Viterbi Algorithm).
    *   **States**: All possible Road Segments near the point.
    *   **Emission Probability**: How close is the point to the segment?
    *   **Transition Probability**: Is it physically possible to move from Segment A to Segment B in 1 second?
    *   **Result**: We find the "Most Likely Sequence" of road segments.

---

## 4. Deep Dive: Routing Algorithms (Why Dijkstra fails) 🏁

Standard Dijkstra is $O(E + V \log V)$. For a continent (50M nodes), this takes ~5 seconds. Too slow.

### 4.1 Contraction Hierarchies (CH) - The Static King
*   **Preprocessing**: We sort nodes by "importance" (Highways > Local Roads). We "contract" (remove) unimportant nodes and add "Shortcut Edges" to preserve distances.
*   **Runtime**: We only search "Upward" in the hierarchy.
*   **Speed**: ~1ms query time.
*   **Drawback**: Re-building the hierarchy takes hours. **Bad for Real-Time Traffic**.

### 4.2 Customizable Contraction Hierarchies (CCH) or CRP (Customizable Route Planning)
*   **Principal Choice**: Split the graph into **Overlay Graphs** (Cells).
*   **Metric Independence**:
    *   **Topology** (Nodes/Edges) changes rarely. We precompute this.
    *   **Weights** (Speed) change constantly.
*   **Live Update**: When Edge #105 changes speed, we only update the specific cells/shortcuts affecting that edge.
*   **Result**: 100ms Routing with Live Traffic.

---

## 5. Deep Dive: The "Red Light" Artifact 🚦

Average speed is misleading. 
*   **Scenario**: Car travels at 60mph, then waits 2 mins at a light. Avg Speed = 10mph.
*   **False Positive**: The system thinks there is a Traffic Jam.
*   **Solution**: **Percentile Filtering**.
    *   We don't use Mean. We use **P85 (85th Percentile)** or **Median**.
    *   We filter out "Zero Speed" events *at intersections* unless the queue length exceeds the expected Red Light duration.

---

## 6. Core API & Data Models 💻

### 6.1 Routing API
```protobuf
service Navigator {
    rpc GetRoute(RouteRequest) returns (RouteResponse);
}

message RouteRequest {
    Point origin = 1;
    Point destination = 2;
    int64 departure_time = 3; // For predictive routing
    RoutingProfile profile = 4; // FASTEST, ECO_FRIENDLY, AVOID_TOLLS
}

message RouteResponse {
    repeated Waypoint path = 1;
    int32 duration_seconds = 2;
    int32 distance_meters = 3;
    repeated TrafficSegment traffic_segments = 4; // Green, Orange, Red
}
```

### 6.2 The Traffic Edge (Redis Graph)
```c
// Key: EdgeID (OSM Way ID + Direction)
// Value: Speed Information
{
  "edge_id": 998877,
  "current_speed": 45,       // Live (Sensors)
  "historical_speed": 50,    // Typical for Tuesday 5PM
  "free_flow_speed": 65,     // Speed Limit
  "confidence": 0.9          // Based on 50 cars
}
```

---

## 7. Principal Extension: Time-Dependent Routing (Future ETA) 🔮

"It takes 20 mins now, but will take 60 mins if you leave in 1 hour."

### 7.1 Spatiotemporal Graph
*   Edge Weights are not static `int`. They are **Functions of Time** $f(t)$.
*   `Weight(Edge, t) = Speed(t)`.
*   **Algorithm**: Time-Dependent Dijkstra.
    *   When the search arrives at Node B at `t=17:00`, we lookup the cost of Edge B->C using the `17:00` weight profile.
    *   **GNN (Graph Neural Networks)**: Used to predict $f(t)$ by learning propagation patterns ("Jam on I-95 spreads to Exit 4 in 10 mins").

---

## 8. Summary for the Interview
1.  **Metric Separation**: "I separated the Graph Topology (Static) from Edge Weights (Dynamic) to allow sub-second updates."
2.  **Noise Filtering**: "HMM for snapping and Percentile Filtering for Red Lights are essential for clean data."
3.  **Hierarchy**: "We cannot route on flat graphs. I used Contraction Hierarchies to speed up queries by 1000x."
