# System Design Interview Guide: GitHub Actions (CI/CD Platform)

This guide covers the design of a **Scale-Out CI/CD Orchestrator** (like GitHub Actions, CircleCI, or GitLab CI).
This is a "Task Scheduling & Distributed Systems" problem.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Trigger**: Trigger a workflow on `git push` or `Web UI`.
*   **Orchestration**: Parse `.yml` files, resolve dependencies (`Job B needs Job A`), and schedule jobs.
*   **Execution**: Run jobs in an isolated environment (Sandboxed).
*   **Logs**: Stream logs in real-time to the user.

### Non-Functional Requirements
*   **Scale**: 10M Repos, 10k pushes/sec (High Throughput).
*   **Isolation**: User code is arbitrary/malicious. Security is #1.
*   **Latency**: Triggers should start jobs within seconds.
*   **Reliability**: "At-least-once" execution.

---

## 2. API Design 🔌
(Internal Orchestrator API)

### A. Trigger Workflow
*   **Endpoint**: `POST /v1/workflows/{id}/dispatch`
*   **Request**: `{"ref": "main", "inputs": {"env": "prod"}}`
*   **Response**: `{"run_id": 12345, "status": "queued"}`

### B. Runner Registration (Long Poll)
*   **Endpoint**: `POST /v1/runners/register`
*   **Request**: `{"os": "linux", "arch": "x64", "labels": ["gpu"]}`
*   **Response**: `{"token": "abc...", "session_url": "wss://runner.github.com/v1/stream"}`

### C. Update Job Status
*   **Endpoint**: `PATCH /v1/jobs/{job_id}`
*   **Request**: `{"status": "completed", "conclusion": "success", "steps": [...]}`

---

## 3. High-Level Architecture
(Diagram Omitted for brevity - same as before)

### Architecture Diagram

```mermaid
graph TD
    subgraph "Control Plane"
        Webhook[Webhook Receiver]
        DB[("SQL DB<br/>Workflow State")]
        Orch["Orchestrator<br/>(DAG Engine)"]
        Queue[("Task Queue<br/>(Redis)")]
    end
    
    subgraph "Compute Plane (The Runners)"
        Scheduler["Scheduler / Dispatcher"]
        
        subgraph "Runner Host 1"
            VM1[microVM-1]
            VM2[microVM-2]
            Agent1[Runner Agent]
        end
        
        subgraph "Runner Host 2 (Autoscaling)"
            VM3[microVM-3]
        end
    end
    
    subgraph "Observability"
        LogService[Log Service]
        S3[(Log Storage)]
        ClientBrowser
    end
    
    Webhook -->|"1. push event"| Orch
    Orch -->|"2. Create Run"| DB
    Orch -->|"3. Enqueue Job A"| Queue
    
    Queue -->|"4. Dequeue"| Scheduler
    Scheduler -->|"5. Assign"| Agent1
    Agent1 -->|"6. Start VM"| VM1
    
    VM1 -.->|"7. Stream Logs"| LogService
    LogService -.->|"8. WebSocket"| ClientBrowser
    LogService -->|"9. Persist"| S3
```

---

## 4. The Orchestrator (DAG Engine) 🧠
The hardest logic part.
*   **Input**: `workflow.yml`.
*   **Process**:
    1.  Parse YAML.
    2.  Build **DAG** (Directed Acyclic Graph).
    3.  Find all "Roots" (Jobs with 0 dependencies).
    4.  Push Roots to `TaskQueue`.
    5.  **Listener**: When Job A finishes -> Update DB -> Check if Job B's dependencies are met -> Push Job B.

---

## 5. Compute: Managing the Runner Pool 🏃‍♂️

### The "Warm Pool" Pattern
*   **Cold Start**: Booting a VM takes time.
*   **Optimization**: Maintain a pool of *pre-warmed*, generic MicroVMs (e.g., Ubuntu 22.04 + Docker + Node.js installed).
*   **Assignment**: When a job comes, claim a warm VM, mount the user's code, execute, and **DESTROY** the VM immediately after (Never reuse dirty VMs).

### Fairness (Noisy Neighbor)
*   **Throttling**: Rate limit per `TenantID`.
*   **Partitioning**: High-paying customers get a dedicated "Premium Runner Pool" so free-tier DDOS doesn't affect them.

### Scheduler High Availability (HA) ⚠️
*   **Question**: What if the Scheduler dies?
*   **Answer**: The Scheduler is **Stateless** or uses **Leader Election**.
    *   **Architecture**: Deploy 3+ Replicas.
    *   **Leader Election**: Uses **Etcd/ZooKeeper**. If Leader dies, a Follower becomes Leader in < 3 seconds.
    *   **State**: The "Truth" is in the **Task Queue (Redis)** and **SQL DB**. The Scheduler is just a worker moving things between them. If it dies, jobs just sit in the Queue for 3 seconds until the new Leader picks them up. Zero data loss.

---

## 6. Real-Time Log Streaming 📜
*   **Scale Problem**: One job can output 10MB of logs in 1 minute. 10k jobs = System wide DDoS.
*   **Design**:
    1.  **Runner Agent (The Shipper)**:
        *   **Option A (Telegraf)**: Good for metrics, "okay" for logs. Easy to configure.
        *   **Option B (Vector/Fluentbit) - 🏆 Winner**: 
            *   Written in Rust (Vector) or C (Fluentbit).
            *   Extremely efficient memory usage (vs Go/Telegraf).
            *   Better at handling backpressure (disk buffering) when network is slow.
        *   **Option C (Filebeat)**: 
            *   Standard Enterprise Choice if you use Elasticsearch (ELK).
            *   Reliable, but slightly heavier on RAM (Go) than Vector.
            *   Excellent for structured logs (JSON parsing).
    2.  **LogService**:
        *   Hot Path (Live): Publishes to **Redis Pub/Sub** channel `logs:{run_id}`. Client WebSocket subscribes to this.
        *   Cold Path (Storage): Flushes to **S3/Blob Storage** for permalink.
    3.  **Client**: Connects via WebSocket. If socket breaks, falls back to fetching S3 chunks.

---

## 7. Deep Dive: Handling Bursts (Queue-Based Load Leveling) 🌊
*   **Scenario**: 10am Monday morning. Everyone pushes code. 10,000 requests/sec.
*   **The Strategy**:
    1.  **Webhook Receiver (Fast ACK)**:
        *   Accepts HTTP POST.
        *   Validates HMAC signature.
        *   Writes to **Kafka/SQS**.
        *   Returns `202 Accepted` immediately. Time taken: < 50ms.
    2.  **The Queue (The Buffer)**:
        *   Effect: The queue grows from 0 to 50,000 items. Kafka absorbs this easily.
    3.  **Autoscaling (The Reaction)**:
        *   **KEDA (Kubernetes Event-Driven Autoscaling)** monitors the specific queue topic.
        *   Rule: `Desired_Replicas = Queue_Depth / 10`.
        *   Result: Cluster scales from 10 Nodes to 1000 Nodes.
        *   *Lag*: It takes ~1 minute to boot new VMs. The Queue holds the jobs safely during this lag.

---

## 8. Critical Concepts Checklist
*   **Idempotency**: Execution ID (RunID) ensures we don't run the same commit twice (unless requested).
*   **Timeouts**: Hard timeout (e.g., 6 hours) to kill zombie jobs.
---

## 9. Deep Dive: Reliability (The Heartbeat Pattern) 💓
*   **Problem**: A Runner crashes (power loss) while executing a job. The DB says `status='IN_PROGRESS'` forever.
*   **Solution**: **Active Leases**.
    1.  **Claim**: Runner sets `status='IN_PROGRESS', heartbeat=NOW()`.
    2.  **Pulse**: Runner explicitly updates `heartbeat` every 30s.
    3.  **Reaper**: A background worker scans for `heartbeat < NOW() - 5m`. If found, resets `status='QUEUED'` (Retry).
    *   *Result*: "At-Least-Once" execution.

## 10. Deep Dive: Log Streaming Internals (Hot vs Cold) 🔥🧊
*   **Hot Path (Real-time)**:
    *   Runner -> Redis Pub/Sub (`channel:job_123`) -> **SSE / WebSocket Server** -> User Browser.
    *   *Why Redis?* **Decoupling & Fan-out**.
        1.  **Fan-out**: If 1,000 users watch a deploy, the Runner shouldn't handle 1,000 connections (it's busy compiling!). The SSE Server handles the crowd.
        2.  **Addressing**: The Runner is in a private subnet; users can't connect to it directly. Redis acts as the "rendezvous point".
    *   *Protocol Choice*: **Server-Sent Events (SSE)** is arguably better than WebSockets here because logs are **Read-only** (Server -> Client). SSE is simpler, HTTP-compatible, and handles retries automatically.
    *   *Retention*: 0s (Ephemeral). Optimized for low latency (< 200ms).
*   **Cold Path (Archival)**:
    *   Runner buffers logs in RAM (4KB chunks).
    *   Runner -> Uploads `part_X.log` to **S3 / Blob Storage**.
    *   *Retention*: Infinite. Cheap.

## 11. Advanced: Dependency Caching (Performance) 🚀
*   **The Issue**: Every build runs `npm install` (2 minutes).
*   **Solution**: Distributed Cache (like S3 but faster).
    *   **Save**: User configures `uses: actions/cache`. Agent tars `node_modules`, hashes `package-lock.json` as key, uploads to S3-Accelerator (Content Addressable Store).
    *   **Restore**: Agent downloads tarball at start.
    *   *Impact*: Build time 5m -> 30s.

## 12. Advanced: Self-Hosted Runners (Enterprise) 🏢
*   **Scenario**: Company code needs internal DB access (VPN). Cloud runners can't reach it.
*   **Architecture Shift**: **Push vs Pull**.
    *   *Cloud Runners*: We **Push** jobs to them (or they poll our cloud queue).
    *   *Self-Hosted*: The Agent runs inside the User's Firewall. It makes an **Outbound Long-Poll** HTTPS connection to GitHub. "Do you have work?".
    *   *Security*: We never open a port into the User's network.

