# System Design: Self-Driving Car Simulation System (Principal Level)

**Level**: Principal Engineer / Staff+
**Scope**: A hyper-realistic, scalable simulation platform (like Waymo's "Carcraft" or Nvidia's "Drive Constellation") that validates safety-critical software before it touches public roads.

---

## 1. Requirements & Constraints (The "Principal" View)

### 1.1 The Challenge: The "Reality Gap"
*   **The Problem**: A simulation is only useful if it matches reality. If the sim says "Safe" but the physics are slightly off, the real car crashes.
*   **The Constraint**: We need **Determinism**. Running the same scenario on Monday and Friday must yield bit-perfect identical results, even if running on different CPU architectures.

### 1.2 The Scale
*   **Throughput**: 25,000 concurrent instances.
*   **Daily Volume**: 10+ Million virtual miles/day.
*   **Latency**: "Hardware-in-the-Loop" (HIL) requires real-time constraints (<100ms ticks). "Cloud Fuzzing" can run faster than real-time (10x).

---

## 2. High-Level Architecture 🏗️

We separate the "World" from the "Agent" via a strict **Hypervisor Interface**.

```mermaid
graph TD
    subgraph "Simulation Cloud (Kubernetes)"
        Orch[Simulation Orchestrator]
        Repo["Scenario Database (Log Replay)"]
        
        subgraph "Sim Pod"
            Engine["Sim Engine (God View)"]
            SensorSim["Sensor Generator (Ray Tracing)"]
            Bridge[Hypervisor Bridge]
        end
    end
    
    subgraph "The 'Brain' (Code Under Test)"
        Perception[Perception Stack]
        Prediction[Prediction & Planning]
        Control[Control Logic]
    end
    
    Orch -->|"Spawn Job"| Engine
    Repo -->|"Load Drive Log #1234"| Engine
    
    Engine -->|"World State"| SensorSim
    SensorSim -->|"Raw Lidar/Camera Bytes"| Perception
    
    Perception --> Prediction
    Prediction --> Control
    Control -->|"Steering/Gas"| Bridge
    Bridge -->|"Update Physics"| Engine
```

### 2.1 Major Components
1.  **Scenario Database**: Contains "Log Replays" (recordings of real drives) and "Synthetic Scenarios" (hand-coded edge cases).
2.  **Sensor Generator**: Uses **Ray Tracing** (e.g., Unreal Engine/Vulcan) to generate photorealistic camera/Lidar data from the 3D world state.
    *   *Insight*: Simplified "Bounding Box" physics is not enough. We need to simulate "Lens Flare", "Rain on Camera", and "Lidar Reflectivity".
3.  **Hypervisor Bridge**: Decouples the simulation tick from the car software.
    *   *Step-Locking*: The Sim waits for the Car. The Car waits for the Sim. This guarantees determinism even if the cloud server is slow.

---

## 3. Core Physics & Determinism ⚙️

### 3.1 The "Butterfly Effect" in Floating Point
*   **Issue**: `0.1 + 0.2` on Intel CPUs might be slightly different than on ARM/AMD due to floating-point rounding modes. In a chaotic system, this divergence causes a car to merge left in one run and merge right in another.
*   **Principal Solution**:
    *   **Fixed-Point Math**: Use integer-based physics libraries (e.g., `libfixmath`).
    *   **Strict IEEE 754 Enforcement**: Compiler flags to disable "Fast Math" optimizations.
    *   **Seed Management**: Global RNG seed controls Traffic, Weather, and Sensor Noise.

### 3.2 Time Management
We deal with two clocks:
1.  **Wall Clock**: Real world time (irrelevant for logic).
2.  **Sim Time**: The monotonic tick count (e.g., `Tick #1042`).
    *   **HIL Mode (Hardware-in-the-Loop)**: Sim Time MUST equal Wall Clock. (Real hardware ECU is plugged in).
    *   **Cloud Mode**: Sim Time runs as fast as CPU allows (e.g., 5x speed).

---

## 4. Advanced Scenarios: "Log Fuzzing" 🧪

We don't just replay logs; we **mutate** them to find bugs.

### 4.1 "What If?" Analysis
*   **Original Log**: Car drives past a pedestrian on the sidewalk.
*   **Fuzzed Log**: We shift the pedestrian's path by 2 meters towards the road.
*   **Constraint Optimization**:
    *   We use **Monte Carlo Tree Search (MCTS)** or **Evolutionary Algorithms** to find the "Most Dangerous" variation of a scenario automatically.
    *   *Goal*: Minimize `Distance_To_Collision`.

---

## 5. Map & World Representation 🗺️

### 5.1 OpenSCENARIO & HD Maps
We rely on sparse **HD Maps** (Lane centerlines, Traffic Lights) plus a **Dynamic Layer**.
*   **Static**: Road geometry, Curb height, Traffic Sign location.
*   **Dynamic**: Traffic Light state, Construction cones (injected events).

### 5.2 The "Ghost Object" Injection
To validate the Perception system without running a full graphical sim:
*   **Mechanism**: We inject "Fake Lidar Points" directly into the raw sensor stream before it reaches the Perception layer.
*   **Benefit**: 1000x faster than Ray Tracing. Tests logic ("Did we stop?") without cost of rendering graphics.

---

## 6. Detailed Interface Design (Adhering to Prompt) 📝

### 6.1 Defining a Simulation Scenario (OpenSCENARIO)
We use a standard DSL (Domain Specific Language) like **OpenSCENARIO 2.0** to define logical scenarios, not just physical positions.

```yaml
scenario: "Cut-in from Left"
actors:
  ego_car:
    model: "Waymo One (Jaguar)"
    behavior: "ExternalControl" # Controlled by the software stack
  npc_car:
    model: "Sedan"
    behavior: "Aggressive"

actions:
  - init:
      ego_car.speed = 30mph
      npc_car.position = ego_car.position + (-10m, 30m) # Behind and Left
  - trigger:
      condition: "Time > 5s"
      action:
        npc_car.change_lane(right, duration=2s) # The Cut-in
```

### 6.2 Designing the Interface with Cars (RPC / Protobuf)
The interface between the Simulator and the Car Software must be **language-agnostic** and **strongly typed**. We use **gRPC/Protobuf**.

```protobuf
service SimulationBridge {
  // 1. Synchronous Step (Step-Locked)
  rpc Tick(SimState) returns (ControlCommand);
}

message SimState {
  int64 tick_id = 1;
  double timestamp = 2;
  
  // Raw Sensor Data (GB/s - usually via shared memory in HIL)
  bytes lidar_point_cloud = 3; 
  bytes camera_image_front = 4;
  
  // Perfect Truth (for training/grading, not for driving)
  repeated Object ground_truth_objects = 5;
}

message ControlCommand {
  // The normalized output from the AV stack
  double steering_angle = 1; // -1.0 to 1.0
  double acceleration = 2;   // m/s^2
  bool emergency_brake = 3;
}
```

---

## 7. Deep Dive: The Step-Locking Protocol 🔒

To guarantee determinism, the Simulator and the AV Stack must run in lock-step. We cannot rely on "wall clock" time.

### 7.1 Sequence Diagram
```mermaid
sequenceDiagram
    participant Orch as Orchestrator
    participant Sim as Simulator (World)
    participant AV as AV Stack (Brain)

    Orch->>Sim: Start Scenario(Seed=123)
    Orch->>AV: Boot(Mode=Simulation)

    loop Every Tick (e.g. 100ms)
        Sim->>Sim: Update Physics(t)
        Sim->>Sim: Render Sensors(t)
        Sim->>AV: RPC Tick(SensorData, t)
        activate AV
        
        Note right of AV: AV processes Frame.<br/>Sim is PAUSED waiting.
        
        AV->>AV: Perception -> Planning -> Control
        AV-->>Sim: RPC Response(Steering, Gas)
        deactivate AV
        
        Sim->>Sim: Apply Controls
        Sim->>Sim: t = t + 100ms
    end
```

### 7.2 Handling "Overruns"
*   **Scenario**: The AV Stack takes 150ms to process a frame, but the tick size is 100ms.
*   **HIL Mode (Real-Time)**: This is a **Failure**. The simulation must flag a "Real-time Deadline Miss".
*   **Cloud Mode (Batch)**: This is **Fine**. The Sim simply waits 150ms. The "Virtual Time" still only advances 100ms. The simulation runs at 0.66x real-time speed.

---

## 8. Principal Extension: Generative AI for Scenarios 🧠

Hand-coding XML scenarios scales linearly. We need exponential scale.

### 8.1 Text-to-Sim (LLM + DSL)
*   **Prompt**: *"Create a scenario where a cyclist runs a red light while it's raining at dusk."*
*   **Pipeline**:
    1.  **LLM (Gemini 1.5/GPT-4)**: Converts prompt -> OpenSCENARIO XML.
    2.  **Validator**: Static analysis checks if the XML is valid (cyclist spawns on a road, not in a building).
    3.  **Sim Engine**: Executes the scenario.

### 8.2 NeRFs for Asset Generation
*   **Problem**: Creating 3D meshes for every city block is expensive.
*   **Solution**: **Neural Radiance Fields (NeRFs)**.
    *   We drive a real car through a city once recording video.
    *   We train a NeRF key.
    *   In Sim, we can view that city from *any* angle (even angles not seen by the original car) with photorealistic lighting.

---

## 7. Summary for the Interview

To pass the "Waymo Bar":
1.  **Don't just build a game**: Emphasize **Determinism** and **Repeatability**.
2.  **Focus on the "Feedback Loop"**: How does a fail in Sim automatically trigger a bug report?
3.  **Mention scale**: "I would run 10,000 variations of this left turn overnight using Spot Instances."

