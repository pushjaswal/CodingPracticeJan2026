# System Design: Disaster Recovery & Business Continuity 🆘

**Level**: Principal Engineer / Staff+
**Scope**: Design the strategy and tooling to survive a Region Outage (e.g., `us-east-1` goes down).

---

## 1. Requirements 📉

### 1.1 Functional Requirements
*   **Failover Control**: Admins must be able to trigger a region failover via API/UI.
*   **Data Replication**: System must replicate stateful data (DB, S3) to the standby region.
*   **Health Monitoring**: Automatically detect region-wide outages (Synthetics).
*   **Drift Detection**: Alert if the Standby environment lacks capacity or config parity with Primary.

### 1.2 Non-Functional Requirements
*   **RPO (Recovery Point Objective)**: Max data loss.
    *   *Critical (Payment Ledger)*: **0 bytes** (Strong Consistency).
    *   *Standard (User Logs)*: **< 15 mins** (Eventual Consistency).
*   **RTO (Recovery Time Objective)**: Max downtime.
    *   *Target*: **< 5 minutes** to route traffic to Standby.
*   **Reliability**: The DR system itself must live *outside* the failure domain (Global Control Plane).
*   **Testability**: Must support "Game Days" (Simulated failures) without impacting Prod users.

---

## 2. Architecture: Failover Strategies 🏰

The cost of DR is proportional to Speed (Lower RTO = Higher Cost).

### 2.1 The Spectrum
| Strategy | RTO (Time) | Cost | Description |
| :--- | :--- | :--- | :--- |
| **Backup & Restore** | Hours/Days | $ | Restore from cold S3 archives. |
| **Pilot Light** | Mins/Hours | $$ | Database is active (Scale=Small), App Servers are OFF (Scale up on demand). |
| **Warm Standby** | Mins | $$$ | Scaled-down copy of Prod running 24/7. |
| **Active-Active** | **~0s** | $$$$ | Both regions serve traffic. Request goes to nearest healthy region. |

### 2.2 Global Traffic Management (GTM)
The "Big Switch" starts at DNS.

```mermaid
graph TD
    User -->|"1. DNS Resolve"| DNS["Global DNS (Route53)"]
    
    DNS -->|"Healthy? Yes"| US_LB[US-East LB]
    DNS -.->|"Healthy? No"| EU_LB[US-West LB]
    
    subgraph "Region A (Primary)"
        US_LB --> App_A[App Servers]
        App_A --> MasterDB[(Primary DB)]
    end

    subgraph "Region B (Standby)"
        EU_LB --> App_B[App Servers]
        App_B --> ReplicaDB[(Replica DB)]
    end

    MasterDB -->|"Async Replication"| ReplicaDB
```

---

## 3. Deep Dive: The Data Problem 💾

Stateless apps are easy to failover. **Stateful Data** is the hard part.

### 3.1 Sync vs Async Replication
*   **Synchronous**: Write to US-East **AND** US-West before returning success.
    *   *Pros*: RPO = 0.
    *   *Cons*: Latency penalty (+70ms). If link dies, Prod stops.
*   **Asynchronous (Standard DR)**: Write to US-East, return success. Replicate to West in background.
    *   *Pros*: Fast.
    *   *Cons*: RPO > 0. If East dies, last few seconds of data are lost.

### 3.2 Principal Technique: "The Global Log"
To mitigate Async/Split-Brain issues:
*   We rely on a **Global Consensus Store** (Paxos/Raft) like Google Spanner or a tuned etcd/ZooKeeper to store **Shard Maps**.
*   When failing over, we update the Shard Map: "Cluster B is now the Leader for Shard 1-100".
*   This prevents "Split Brain" (where both regions think they are Master).

---

## 4. Deep Dive: Testing (Chaos Engineering) 🌪️

A DR plan that isn't tested is a hallucination.

### 4.1 Game Days
*   **Frequency**: Quarterly.
*   **Action**: artificially sever the network link to `us-east-1` or shut down the primary DB.
*   **Goal**: Measure *actual* RTO vs *Paper* RTO.

### 4.2 Automated Drift Detection
*   **Problem**: Region A grows (new microservices, larger instance types), but Region B (Standby) is forgotten.
*   **Solution**: Infrastructure as Code (Terraform).
    *   Bot checks: `Diff(Region_A_Terraform, Region_B_Terraform)`.
    *   Alerts if Standby capacity < 80% of Primary.

---

## 5. Implementation: The Failover Button 🔴

We need an API to trigger the event. It shouldn't be manual SSH.

### 5.1 The Control Plane API

```protobuf
service DisasterRecovery {
    // The "Big Red Button"
    rpc InitiateFailover(FailoverRequest) returns (FailoverStatus);
    
    // Check replication lag
    rpc GetReadiness(RegionID) returns (ReadinessReport);
}

message FailoverRequest {
    string impacted_region = 1; // "us-east-1"
    string target_region = 2; // "us-west-2"
    bool force_promote = 3; // "True = Accept Data Loss (RPO > 0)"
}
```

### 5.2 The Runbook Execution (Workflow)
1.  **Block Traffic**: Update DNS / Edge WAF to drain Primary.
2.  **Fence Database**: Ensure Primary DB cannot accept writes (Stonith).
3.  **Promote Replica**: Command Standby DB to become Leader.
4.  **Scale Up**: Trigger Auto Scaling Groups in Standby to handle full load.
5.  **Route Traffic**: Update DNS to point to Standby.

---

## 6. Principal Extension: Soft Failures (Grey Failures) 🌫️

Region hard-down is easy (Health checks fail). What if the region is just *slow* or throwing 5% errors?
*   **Strategy**: **Cell-Based Architecture**.
*   We don't shift *everyone* at once.
*   We move **5% of traffic** (Cell 1) to the DR region.
*   If success, we move Cell 2.
*   This prevents "Thundering Herd" from crushing the cold standby region.

---

## 7. Summary for the Interview
1.  **It's all about RPO/RTO**: Start by asking "How much data can we lose?".
2.  **Data Gravity**: Moving apps is easy, replicating state is hard. Discuss Sync vs Async.
3.  **Split Brain**: Mention fencing/leasing to prevent data corruption during failover.
