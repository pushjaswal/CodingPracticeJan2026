# System Design Interview Guide: AI Model Deployment (LLM Inference)

This guide covers the design of a **Large Language Model (LLM) Inference Platform** (like ChatGPT, Claude, or internal enterprise AI platforms). This is a cutting-edge System Design question relevant to OpenAI, Anthropic, and heavy AI adopters.

---

## 1. Requirements Clarification

### Functional Requirements
*   **completions(prompt)**: Input text, output generated text.
*   **Streaming**: Output should appear token-by-token (Typing effect).
*   **Model Selection**: Support multiple models (GPT-4, GPT-3.5, Llama-3).

### Non-Functional Requirements
*   **Low Latency (TTFT)**: Time To First Token should be < 200ms.
*   **High Throughput**: Maximize tokens generated per second per GPU.
*   **Scalability**: Handle variable load, expensive GPU resources.
*   **Hardware Efficiency**: Maximizing GPU utilization (Memory & Compute).

---

## 2. API Design 🔌
(Standard OpenAI-compatible Completion API)

### A. Create Completion (Stream)
*   **Endpoint**: `POST /v1/completions`
*   **Headers**: `Transfer-Encoding: chunked`, `Content-Type: text/event-stream`
*   **Request**:
    ```json
    {
      "model": "gpt-4",
      "prompt": "Designing a KV store...",
      "max_tokens": 1000,
      "stream": true
    }
    ```
*   **Response (Server-Sent Events)**:
    ```
    data: {"token": "The", "index": 0}
    data: {"token": " first", "index": 1}
    ...
    data: [DONE]
    ```

---

## 3. The Core Design Decision: Static vs. Continuous Batching 🧠
**Where does this happen?**
This logic lives **inside the Inference Worker** (e.g., the Python/C++ process wrapping the GPU, like vLLM or TGI), **NOT** at the Load Balancer.

### A. The Problem (Static Batching)
*   You receive 4 requests. You send them to the GPU as a batch of 4.
*   Request A (short): Finishes in 100ms.
*   Request B (long): Finishes in 2000ms.
*   **The Waste**: Request A cannot return until Request B finishes. The GPU slots for A are idle for 1900ms.

### B. The Solution (Continuous/Iteration-Level Batching)
*   **Mechanism**: LLMs generate 1 token at a time.
*   **The Loop**:
    1.  Run 1 forward pass for all active requests.
    2.  Check: Did Request A generate an `<EOS>` token?
    3.  **Yes**: Remove A from the batch. **Immediate Eject**.
    4.  **Inject**: Pull pending Request E from the queue and add it to the batch for the *next token step*.
*   **Result**: The GPU always computes `Batch_Size` tokens, never waiting for stragglers.
*   **Impact**: 20x higher throughput than static batching.

### C. Security Note (Multi-Tenancy) 🛡️
*   **Question**: If User A and User B are in the same batch, does data leak?
*   **Answer**: No. We use an **Attention Mask**.
*   **Mechanism**: The attention matrix is strictly segmented. A token from User A is mathematically forced to have 0.0 attention weight towards any token from User B. They share the same Silicon (ALU) for speed, but never share State.

### D. Visualizing the Loop (Step-by-Step) 🔄
This Sequence Diagram shows exactly how the **Scheduler** eliminates idle time.

```mermaid
sequenceDiagram
    participant Queue as Request Queue
    participant Sched as Batch Scheduler
    participant GPU as GPU Core (Compute)
    
    Note over Sched, GPU: --- Iteration 1 ---
    Sched->>GPU: Run Batch [Req A, Req B]
    GPU-->>Sched: Result: {A: "is", B: "the"}
    Note right of Sched: Both incomplete. Continue.

    Note over Sched, GPU: --- Iteration 2 ---
    Sched->>GPU: Run Batch [Req A, Req B]
    GPU-->>Sched: Result: {A: "<EOS>", B: "best"}
    
    rect rgb(255, 200, 200)
        Note right of Sched: 🛑 Req A Finished!
        Sched->>Sched: Eject Req A (Free Slot)
    end
    
    rect rgb(200, 255, 200)
        Note right of Sched: 🟢 Slot Free! Fetch New.
        Sched->>Queue: Get Next Request
        Queue-->>Sched: Return Req C
        Sched->>Sched: Inject Req C
    end

    Note over Sched, GPU: --- Iteration 3 ---
    Sched->>GPU: Run Batch [Req B, Req C]
    GPU-->>Sched: Result: {B: "cat", C: "Hello"}
    Note right of Sched: ZERO GPU Idle Time.
```

---

## 4. Data Model

### Core Entities
1.  **Model Artifacts**: Weights stored in S3/Blob Storage (Petabytes).
2.  **Request Queue**: Priority Queue for incoming prompts.
3.  **KV Cache State**: Ephemeral state stored in GPU Memory (VRAM).

---

## 5. Architecture Diagram

```mermaid
graph TD
    subgraph "Control Plane"
        User -->|"HTTPS (Stream)"| LB["Smart Load Balancer<br/>(Token-Aware)"]
        LB --> Gateway[API Gateway]
        
        subgraph "Safety Layer"
            SafetyMod["Safety Sidecar<br/>(PII/Toxicity Check)"]
        end
        
        Gateway <-->|"1. Sync Check"| SafetyMod
        Gateway -->|"2. Enqueue"| Scheduler[Global Scheduler]
    end

    subgraph "Compute Plane (GPU Cluster)"
        Scheduler -->|"3. Assign Batch"| Node1
        
        subgraph "Inference Node (vLLM)"
            LocalSched["Local Batch Scheduler"]
            LoRAM["LoRA Adapter Manager"]
            
            subgraph "Tensor Parallel Group (NVLink)"
                GPU1["GPU 1 (Wait Shard A)"]
                GPU2["GPU 2 (Wait Shard B)"]
                GPU1 <-->|"Sync (All-Reduce)"| GPU2
            end
            
            LocalSched --> LoRAM
            LoRAM -->|"Inject Adapter"| GPU1
            LoRAM -->|"Inject Adapter"| GPU2
        end
        
        Node1 -.->|"4. Stream Output"| SafetyMod
    end
    
    S3[("Model Registry<br/>(Base Weights + LoRA)")] -.-> LoRAM
    S3 -.-> GPU1
```

---

## 6. Critical Concepts (Must Apply)

### A. KV Cache (Key-Value Cache)
*   **Concept**: An LLM generates token $T_{N+1}$ based on all previous tokens $T_{1}..T_{N}$. Re-calculating attention matrices for $T_{1}..T_{N}$ every step is wasteful ($O(N^2)$).
*   **Solution**: Cache the Key (K) and Value (V) matrices for past tokens.
*   **Impact**: Memory bound. The KV cache grows linearly with sequence length. 
*   **Interview Tip**: "LLM Inference is often **Memory Bandwidth Bound**, not Compute Bound, due to loading weights and KV cache."

### B. PagedAttention (Memory Management)
*   **Problem**: Pre-allocating contiguous memory for KV cache causes fragmentation (like old OS memory). If you reserve 2048 tokens but user generates 100, you waste VRAM. OOMs happen fast.
*   **Solution**: **PagedAttention** (inspired by OS Virtual Memory).
    *   Break KV cache into fixed-size blocks ("pages").
    *   Allocating pages on-demand. Non-contiguous physical memory looks contiguous to the model.
    *   *Result*: Near-zero memory waste, higher max batch size.

### C. Speculative Decoding (Latency Optimization)
*   **Concept**: Big models (GPT-4) are slow. Small models (GPT-2) are fast but dumb.
*   **Mechanism**:
    1.  Small "Draft Model" generates 5 tokens quickly.
    2.  Big "Oracle Model" runs *once* in parallel to verify all 5 tokens.
    3.  If correct, keep them. If wrong, discard and correct.
*   **Benefit**: 2-3x speedup with no loss in quality.

---

### D. Protocol Choice: SSE vs. WebSockets
*   **Server-Sent Events (SSE)**: The industry standard for LLM streaming (used by OpenAI).
    *   *Why*: Simple HTTP (one-way), firewall friendly, easy to retry with standard headers. Ideal because the user sends 1 prompt and receives N tokens (1-to-many).
    *   *Use Case*: Chat interfaces, simple completion APIs.
*   **WebSockets**:
    *   *Why*: Bidirectional. Necessary for "Voice Mode" or Real-time interruptions where the user talks *while* the model talks.
    *   *Cons*: Stateful connections are harder to load balance at L7 levels.

---

## 7. Advanced Patterns

### A. Safety & Moderation Layer (The "Sidecar")
In real production systems (ChatGPT), we don't just run the model.
*   **Pre-Processing**: Check input for sensitive PII or banned keywords.
*   **Post-Processing**: Run a specialized lightweight "Safety Model" (e.g., a BERT classifier) on the *streaming output* in parallel. If it detects violation, cut the stream immediately.

### B. LoRA Adapters (Multi-Tenancy)
*   **Problem**: Hosting a full fine-tuned 175B model for every customer is impossible ($$ and RAM).
*   **Solution**: **LoRA (Low-Rank Adaptation)**.
    *   Freeze the base model weights.
    *   Train a tiny "adapter" layer (10-100MB) for the specific task.
    *   **Inference**: Load base model *once*. Dynamically swap tiny adapters per request batch.
    *   *Result*: Serve 1000s of fine-tuned models on one GPU.

### C. Smart Load Balancing (Token-Aware)
*   **Problem**: Round-robin fails because one request might take 1 second (2 tokens) and another 1 minute (1000 tokens).
*   **Solution**: **Least-Outstanding-Tokens** (or Queue Depth). The Load Balancer (or comprehensive Scheduler) tracks the estimated workload on each node and routes to the least busy GPU.

### D. Tensor Parallelism (Scaling)
*   **Problem**: Model weights (e.g., 70B parameters = 140GB FP16) don't fit on one GPU (80GB).
*   **Solution**: Split the specialized matrix multiplications across N GPUs.
    *   Requires ultra-fast interconnect (NVLink) because GPUs must sync after every layer.

---

## 8. Edge Cases & Resilience 🛡️

### A. GPU Failures (The "Just Restart" Rule)
*   **Scenario**: An H100 GPU overheats and dies mid-generation.
*   **Why not Checkpoint?**:
    *   H100 VRAM = 80GB.
    *   PCIe Bandwidth = 64GB/s (Optimistic).
    *   To save state, you must dump 80GB to disk. This takes ~2-5 seconds.
    *   *Inference Latency* is usually < 2 seconds.
    *   **Correction**: It is faster to **re-compute** the request from scratch on a healthy node than to load a checkpoint. Inference is treated as "Stateless" for reliability purposes.

### B. Spot Instance Live Migration (Pro Level)
*   **Scenario**: AWS sends a `SIGTERM` (30-second warning) to reclaim the Spot Instance (saving 70% cost).
*   **Strategy 1 (Re-Compute)**: easy. Drop the request, let the Load Balancer retry on another node. User sees a stutter.
*   **Strategy 2 (KV Cache Migration)**: Hard.
    *   Instead of dropping, we stream the **KV Cache** (the "Memory" of the current conversation) over RDMA/InfiniBand to a standby node.
    *   The standby node loads the KV cache and resumes generation validly.
    *   *Constraint*: Requires massive network bandwidth (~400Gbps) to migrate before the 30s timer kills the node.

### C. Chunked Prefill (Solving Head-of-Line Blocking)
*   **The Problem**:
    *   Request A (The "Book"): User uploads 100k tokens of text. GPU needs 5 seconds to "Read" (Prefill) it.
    *   Request B (The "Hello"): Arrives 1ms later.
    *   **Result**: Request B waits 5 seconds. Latency spikes.
*   **The Solution**:
    *   **Phase Separation**: LLM inference has 2 phases: **Prefill** (Compute Heavy) and **Decode** (Memory Heavy).
    *   **Chunking**: We split Request A's prefill into 512-token chunks.
    *   **Interleaving**:
        1.  Process Req A (Chunk 1).
        2.  *Check Queue*.
        3.  Process Req B (Complete). ⚡️
        4.  Process Req A (Chunk 2).
    *   *Result*: Short queries remain fast even when the system is reading huge documents.

---

## 9. Deep Dive: Hardware & Math (Staff Level)

### A. Tensor Parallelism (TP) 🧠
*   **The Problem**: A 70B parameter model in FP16 takes **140GB** of RAM. The NVIDIA H100 has only **80GB**. The model literally does not fit.
*   **The Logic**: We can't just put "Layers 1-40" on GPU 1 and "Layers 41-80" on GPU 2 (Pipeline Parallelism) because GPU 2 would be idle while GPU 1 works (high latency). We need both working *simultaneously*.
*   **The Math (Column Parallelism)**:
    *   Matrix multiplication: $Y = X \cdot W$
    *   We split the big weight matrix $W$ into two vertical chunks $W_1$ and $W_2$.
    *   **GPU 1** computes $Y_1 = X \cdot W_1$
    *   **GPU 2** computes $Y_2 = X \cdot W_2$
    *   **Sync**: At the end, we concatenate results $[Y_1, Y_2]$.
*   **The Cost**: GPUs must exchange data after *every single layer*. This requires **NVLink** (900 GB/s), which is why you can't do TP across different servers (Ethernet is too slow).

### B. LoRA (Low-Rank Adaptation) 🎭
*   **The Problem**: "Fine-tuning" usually means updating all 175 billion weights ($W$). Saving a copy of $W$ for every customer is impossible ($175B \times 4$ bytes $\times 1000$ customers).
*   **The Math**:
    *   Instead of changing $W$, we freeze it.
    *   We model the change $\Delta W$ as two tiny matrices $A$ and $B$.
    *   $\Delta W \approx A \times B$
    *   *Rank (r)* is small (e.g., 8 or 16).
    *   Inference: $Output = X \cdot W_{frozen} + X \cdot (A \cdot B)$
*   **The Benefit**:
    *   $W$ size: 350GB.
    *   $A \cdot B$ size: **100MB**.
    *   We can load 100 different $(A \cdot B)$ adapters into VRAM and switch between "Lawyer Mode" and "Doctor Mode" per request instantly.

### C. Hardware Topology Diagram (The Physical Layer)
This diagram shows how we wire up an **H100 Node** for Tensor Parallelism.

```mermaid
graph TD
    subgraph "Cluster (1000+ Nodes)"
        Switch[InfiniBand Switch]
        
        subgraph "Node A (Physical Server)"
            
            subgraph "TP Group 1 (Model Instance A)"
                GPU0[GPU 0] <==>|"NVLink (900GB/s)"| GPU1[GPU 1]
                GPU1 <==>|"NVLink"| GPU2[GPU 2]
                GPU2 <==>|"NVLink"| GPU3[GPU 3]
            end
            
            subgraph "TP Group 2 (Model Instance B)"
                GPU4[GPU 4] <==>|"NVLink"| GPU5[GPU 5]
                GPU5 <==>|"NVLink"| GPU6[GPU 6]
                GPU6 <==>|"NVLink"| GPU7[GPU 7]
            end
            
            CPU[Hostname CPU]
            
            CPU -.->|"PCIe"| GPU0
            CPU -.->|"PCIe"| GPU4
            
            NIC[Network Card] <-->|"InfiniBand"| Switch
        end
        
        subgraph "Node B"
            NIC_B[Network Card] <-->|"InfiniBand"| Switch
        end
    end
```

