# System Design: Robotaxi Fleet Management System 🚖

**Level**: Principal Engineer / Staff+
**Scope**: Design the "Brain" that controls a fleet of 100,000 autonomous vehicles. It decides *who* picks up *whom* and *where* cars go when idle.

---

## 1. Requirements & Constraints 📉

### 1.1 The "Global Optimization" Problem
*   **Uber/Lyft**: Drivers are independent contractors. You "offer" a ride, they accept/decline.
*   **Waymo/Robotaxi**: We **own** the fleet. We don't "offer"; we **assign**.
*   **Constraint**: A "Greedy" assignment (nearest car to user) is suboptimal.
    *   *Example*: Car A is 1 min away but has low battery. Car B is 3 mins away but fully charged. Using Car A might cause a roadmap block later.

### 1.2 Scale & Latency
*   **Fleet size**: 100,000 Active Vehicles.
*   **Demand**: 10 Million Trips/Day (~100/sec avg, ~1000/sec peak).
*   **SLA**: Dispatch decision within **200ms**.
*   **Double Booking**: Strictly forbidden. A car cannot be promised to two users.

---

## 2. Architecture: The Event-Driven Loop 🔄

We move away from CRUD. The Fleet is a **State Machine**.

```mermaid
graph TD
    subgraph "Clients"
        UserApp["Passenger App"]
        Car["Robotaxi (Edge)"]
    end

    subgraph "Dispatch Core (The Brain)"
        Ingest["Event Ingest (Kafka)"]
        StateMgr["Fleet State Manager (Flink/Redis)"]
        Matcher[Global Matcher Service]
        Router[Pathfinder Service]
    end

    subgraph "Storage"
        GeoIndex[("Geo Index (Redis+H3)")]
        TripDB[("Trip History (Spanner)")]
    end

    UserApp -->|"1. Request Ride"| Ingest
    Car -->|"1. Location/Battery"| Ingest
    
    Ingest --> StateMgr
    StateMgr -->|"Update Pos"| GeoIndex
    
    StateMgr -.->|"Window: 5s Batch"| Matcher
    Matcher -->|"Query Supply/Demand"| GeoIndex
    Matcher -->|"Calculate ETA"| Router
    
    Matcher -->|"2. Assignment"| StateMgr
    StateMgr -->|"3. Dispatch Command"| Car
    StateMgr -->|"3. Car Arriving"| UserApp
    
    Car -.->|"4. Trip Update (Pickup/Dropoff)"| Ingest
    StateMgr -.->|"4. Notify User"| UserApp
```

---

## 3. Deep Dive: The Dispatch Algorithm (Batching) 🧮

### 3.1 Terminology: "Global" Optimization vs "Planet" Scope
*   **"Global"** here means **Mathematical Global Optimum** within a constrained set (e.g., San Francisco). It does NOT mean one computer running the whole world.
*    We physically **Shard** the matcher by City (`SF_Shard`, `NY_Shard`).

### 3.2 Why not Greedy? (FCFS)
*   **Scenario**: User A @ 12:00:01 (Downtown), User B @ 12:00:02 (Suburb).
*   **Greedy**: Car X assigned to A immediately.
*   **Reality**: Car X was the *only* car near B. Car Y was also near A.
*   **Result**: B waits 20 mins. A waits 1 min.
*   **Global (City-Wide) Optimal**: X -> B (5 min wait), Y -> A (2 min wait). Total wait 7 vs 21.

### 3.3 The Algorithm: Batched Bipartite Matching
1.  **Temporal Windowing (The "Wait")**:
    *   We do **NOT** assign User A immediately at 12:00:01.
    *   We **accumulate** all requests into a bucket for **Window Size = 5 seconds**.
    *   *User Experience*: The app shows a spinning "Finding your ride..." for ~2-3 seconds. This tiny delay allows us to see User B (who arrives at 12:00:02) and make the swap.
2.  **Graph Construction** (Per City Shard):
    *   Start Nodes: All Passengers in the 5s bucket.
    *   End Nodes: All Available Cars.
    *   Edges: Feasible trips (ETA < 15 mins).
    *   Weights: `Cost = ETA + BatteryPenalty + RebalanceScore`.
3.  **Solver**: Run **Hungarian Algorithm** (or Min-Cost Max-Flow) on the weighted bipartite graph.
4.  **Execute**: Commit assignments atomically.

---

## 4. Deep Dive: Geospatial Indexing (H3 vs S2 vs Geohash) 🗺️

How do we query "All cars near Market St"? We need a spatial index.

### 4.1 The Options
| Library | Shape | Creator | Pros | Cons |
| :--- | :--- | :--- | :--- | :--- |
| **Geohash** | Rectangles | Public Domain | String-based (easy prefix search). | **Distortion**: Cells near poles are tiny. Neighbors are hard to calculate. |
| **Google S2** | Rectangles (Hilbert Curve) | Google | Fast. Good for "Container" queries (Is point inside box?). | **Shape Variance**: Cell areas vary by ~50%. 4 Neighbors. |
| **Uber H3** | **Hexagons** | Uber | **Uniform Area**. 6 Equidistant Neighbors. Perfect for "Smoothing". | Slightly slower Compute. Harder to subdivide perfectly (Hexagon != 7 Hexagons). |

### 4.2 Why Waymo chooses H3 (Hexagons)
*   **The "Radius" Problem**: In S2 (Squares), the distance to the diagonal corner is `√2 * side`. In H3 (Hexagons), the center-to-edge distance is nearly constant. This makes "K-Ring" queries (find all neighbors within 2 hops) physically accurate for "Ride Radius".
*   **Smoothing**: When predicting demand, square grids create sharp, artificial edges. Hexagons smooth the gradient of "Demand Probability".

### 4.3 The "Sharding" Strategy
*   We shard the `FleetState` Redis cluster by **H3 City-Level Cell** (Resolution 5).
*   *Advantage*: All cars and users in "San Francisco" are on Shard 1. "New York" is on Shard 2.
*   *Edge Case*: Boundary crossings? We duplicate the car's state to neighboring shards (Ghost Entries) if it's near a city border.

### 4.4 Handling Density: Hierarchical Resolution (Zooming In/Out)
How do we handle **Times Square** (Dense) vs **cornfields in Kansas** (Sparse)?
*   We do **NOT** change the grid size dynamically (doing so breaks math).
*   Instead, we use **Parent/Child Relationships** in H3.
    *   **Level 9 (Mini-block)**: We index *everything* at this high resolution first.
    *   **The Query Logic**:
        1.  User is in Kansas. Check `Level 9` neighbor ring. **Result: 0 cars**.
        2.  **Zoom Out**: Convert User's H3 index to Parent (`Level 7`).
        3.  Check `Level 7` neighbors. **Result: Found a car 5km away**.
    *   *Insight*: In Times Square, we satisfy the query at Loop 1 (Level 9). In Kansas, the query automatically expands to Loop 3 (Level 7) effectively covering a larger area without changing the database schema.

### 4.5 Visualizing the Hierarchy
```mermaid
graph TD
    subgraph "Resolution 7 (Neighborhood - Parent)"
        Res7[Hexagon R7: 'Bay Area']
    end
    
    subgraph "Resolution 8 (Blocks - Children)"
        Res8_1[Hexagon R8]
        Res8_2[Hexagon R8]
        Res8_3[Hexagon R8]
    end
    
    subgraph "Resolution 9 (Street - Grandchildren)"
        Res9[Hexagon R9: 'Market St']
    end
    
    Res7 -->|Contains 7 Children| Res8_1
    Res7 --> Res8_2
    Res7 --> Res8_3
    
    Res8_1 -->|Contains 7 Children| Res9
    
    Query[User Query: 'Find Car'] --> Res9
    Res9 -.->|Empty? Zoom Out| Res8_1
    Res8_1 -.->|Empty? Zoom Out| Res7
```

### 4.6 What is "Resolution"? (The Zoom Level)
Think of H3 Resolution as **"Camera Altitude"**.
*   **Resolution 0**: Use 122 hexagons to cover the entire Earth. (Size: Continents).
*   **Resolution 15**: Use billions of hexagons. (Size: A coffee table).

| Resolution | Edge Length | Area (approx) | Use Case |
| :--- | :--- | :--- | :--- |
| **Res 0** | 1,100 km | 4,000,000 km² | Defining "North America" |
| **Res 5** | 8.5 km | 250 km² | **Sharding Key** (City Level) |
| **Res 7** | 1.2 km | 5 km² | **Rebalancing** (Neighborhoods) |
| **Res 9** | 170 m | 0.1 km² | **Ride Matching** (City Blocks) |

*   **Logic**: We store the car location at **Res 15** (High Precision) but we *index* it at **Res 9** (Ride Matching).

---

## 5. Principal Extension: Dynamic Rebalancing (Reinforcement Learning) 🧠

Empty cars burning gas/electrons is money lost.

### 5.1 The "Heatmap" Prediction
*   **Input**: Historical Demand (Last 4 Fridays), Real-time Events (Giants Game ended), Weather (Rain).
*   **Model**: LSTM or Transformer forecasting "Demand Probability" per H3 Cell for `T+30mins`.

### 5.2 The Policy Network (RL)
*   **State**: Current spread of idle cars.
*   **Action**: "Move Car #42 to Cell `8928308`".
*   **Reward**: `(Trips Fulfilled) - (Cost of Rebalancing Miles)`.
*   **Outcome**: The fleet "pre-positions" itself. Cars drive *towards* the Stadium at the 8th inning, *before* the game ends.

---

## 6. Deep Dive: Vehicle State Machine (The FSM) 🤖

Every car is a Finite State Machine.

### 6.1 States
1.  `IDLE`: Moving to rebalance or parked.
2.  `EN_ROUTE_PICKUP`: Assigned, driving to passenger.
3.  `ARRIVED`: Waiting at curb.
4.  `ON_TRIP`: Carrying passenger.
5.  `UNAVAILABLE`: Low Battery (<10%), Maintenance, or Cleaning Required.

### 6.2 Concurrency Control (Distributed Locking)
*   **Race Condition**: Dispatcher A tries to assign Car X. Maintenance Service tries to recall Car X for flat tire.
*   **Solution**: **Optimistic Concurrency Control (CAS)**.
    *   `UPDATE vehicles SET state='EN_ROUTE', version=v+1 WHERE id='car_x' AND version=v`
    *   If DB returns 0 rows, Dispatcher A fails and retries (selecting a different car).

---

## 7. Core API & Data Models 💻

### 7.1 Dispatch Service (gRPC)

```protobuf
service Dispatcher {
    // User App calls this
    rpc RequestRide(RideRequest) returns (RideStatus);
    
    // Polling / Stream for updates
    rpc WatchRide(RideID) returns (stream RideEvent);
}

message RideRequest {
    string user_id = 1;
    LatLng pickup = 2;
    LatLng dropoff = 3;
    int32 passengers = 4;
    bool wheelchair_accessible = 5;
}
```

### 7.2 Fleet Store (Redis + SQL)

**Redis (Hot State)**
```
Key:   car:{id}
Value: {
  "geo": "8928308280fffff",
  "state": "IDLE",
  "battery": 82,
  "last_ping": 1679810200
}
```

**Spanner (Persistent Ledger)**
```sql
CREATE TABLE trips (
    trip_id string PRIMARY KEY,
    user_id string,
    vehicle_id string,
    state string, -- 'CREATED', 'ASSIGNED', 'COMPLETED'
    
    pickup_loc_h3 string,
    dropoff_loc_h3 string,
    
    fare_total cents,
    
    -- Timestamps
    requested_at timestamp,
    assigned_at timestamp,
    picked_up_at timestamp,
    dropped_off_at timestamp
) INTERLEAVE IN PARENT (users);
```

---

## 8. Principal Extension: Handling "The Edge Cases" ⚠️

### 8.1 "The Vomit Fraud" (Cleaning)
*   **Trigger**: Passenger leaves, Car Interior Camera uses CV to detect mess.
*   **Action**:
    1.  Car State -> `UNAVAILABLE (Cleaning)`.
    2.  Dispatcher routes car to `Depot #4`.
    3.  A Cleaning Ticket is issued.
    4.  User is flagged (Manual review for cleaning fee).

### 8.2 "Lost Communication" (Dead Nodes)
*   **Scenario**: Car enters tunnel, heartbeat stops.
*   **Logic**:
    *   `T+10s`: Warn Operator.
    *   `T+60s`: Mark `POSSIBLE_STALLED`. Remove from Dispatch Pool.
    *   `T+5min`: Dispatch "Rescue Vehicle" (Tow truck or Field Ops).

---

## 9. Summary for the Interview
1.  **Ownership advantage**: "Since we own the fleet, we can perform Global Optimization (Batching), which is superior to Greedy matching."
2.  **Pre-positioning**: "We use RL to move cars to demand *before* it happens."
3.  **H3 is King**: "Hexagons are the standard for spatial indexing."
