# System Design Interview Guide: ChatGPT App (Conversational AI Product)

This guide covers the design of a **Conversational AI Platform** (like ChatGPT, Claude, or Bard).
This is a "Stateful Session & Streaming" problem.

> **Note**: This design focuses on the **Product Layer** (Web App, History, Context). For the **GPU Inference Layer**, see `AIModelDeployment.md`.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Chat Interface**: Conversational style. Bot remembers previous questions ("Context").
*   **Streaming**: Responses appear token-by-token (Typewriter effect).
*   **History**: Users can view/resume past conversations.
*   **Regenerate**: User can edit a prompt and fork the conversation tree.

### Non-Functional Requirements
*   **Latency**: "Time to First Token" (TTFT) < 500ms.
*   **Throughput**: 100M Daily Active Users.
*   **Consistency**: Eventual consistency for history is fine.

---

## 2. API Design 🔌
(Server-Sent Events for Streaming)

### A. Chat Completion (Stream)
*   **Endpoint**: `POST /v1/chat/completions`
*   **Request**:
    ```json
    {
      "conversation_id": "conv_123",
      "model": "gpt-4",
      "messages": [{"role": "user", "content": "Hello"}]
    }
    ```
*   **Response (SSE)**:
    *   `data: {"id": "msg_99", "delta": {"content": "Hello"}}`
    *   `data: {"id": "msg_99", "delta": {"content": " world"}}`
    *   `event: DONE`

---

## 3. Core Design Decision: Server-Sent Events (SSE) 🌊
*   **The Problem**: LLM Inference is slow. Generating a paragraph takes 5 seconds.
    *   *Polling?* Bad UX.
    *   *Wait for full response?* User thinks app crashed.
*   **The Solution**: **Server-Sent Events (SSE)**.
    *   Client opens specialized connection.
    *   Server pushes tokens `T1, T2, T3...` as they are generated.
    *   *Why not WebSockets?* WebSockets are bidirectional (Client <-> Server). Chat is mostly One-Way (Server -> Client). SSE is lighter, HTTP-compatible, and handles firewalls better.

---

## 3. High-Level Architecture

### The Components
1.  **Chat Service**: Orchestrator. Handles State & Context.
2.  **Inference Cluster**: The GPU workers (stateless).
3.  **Context Store (NoSQL)**: DynamoDB/Cassandra to store chat logs.
4.  **Vector DB**: Optional (for RAG/Long-term memory).

### Architecture Diagram

```mermaid
graph TD
    subgraph "Client"
        Browser
    end
    
    subgraph "Application Plane"
        LB[Load Balancer]
        ChatSvc["Chat Service<br/>(Go/Java)<br/>(Context Builder Logic)"]
        ContextStore[("DynamoDB<br/>(History)")]
        VectorDB[("Vector DB<br/>(RAG Knowledge)")]
    end
    
    subgraph "Safety Layer"
        SafetySvc["Safety Sidecar<br/>(DistilBERT)"]
    end
    
    subgraph "AI Plane"
        Inference["Inference Service<br/>(vLLM / Triton)"]
        GPU[(H100 Cluster)]
    end
    
    Browser -->|"1. POST /message"| LB
    LB --> ChatSvc
    
    ChatSvc <-->|"2. Fetch History"| ContextStore
    ChatSvc -.->|"2a. Retrieve Context"| VectorDB
    
    ChatSvc -->|"3. Check Safety"| SafetySvc
    SafetySvc -- "Pass" --> ChatSvc
    
    ChatSvc -->|"4. Stream Request<br/>(Prompt + History + RAG)"| Inference
    
    Inference -->|"5. Generate"| GPU
    GPU -.->|"6. Stream Tokens"| Inference
    
    Inference -.->|"7. SSE Stream"| ChatSvc
    ChatSvc -.->|"8. Forward Stream"| Browser
    
    ChatSvc -.->|"9. Async Save"| ContextStore
```

---

## 4. State Management: The "Context Window" 🧠
The Model is stateless. It does not remember you.
You must send **The Entire Conversation** with every request.

### The Algorithm
1.  User sends: "What is the capital of France?"
2.  Server sends to Model: `[System: Be helpful, User: What is the capital of France?]`
3.  Model replies: "Paris."
4.  User sends: "And usually the weather?"
5.  Server sends to Model: `[System:..., User: Capital?, Bot: Paris, User: Weather?]`

### The Limit (Truncation Strategy)
*   **Problem**: Models have limits (e.g., 4k tokens). History grows forever.
*   **Strategy**: **Sliding Window**.
    *   If `Length(History) > 4000`: Drop the *oldest* messages.
    *   *Refinement*: Keep the `System Prompt` (Instructions) + Last N messages. Summarize the middle if needed.

## 8. Deep Dive: Context Management & Compression 🗜️
*   **The User's Question**: "What if I talk for 5 hours? Do I lose the beginning?"
*   **Visualizing the Buffer**:
    *   `[System Prompt] [Msg 1] [Msg 2] ... [Msg 50] [New Prompt]`
*   **Strategy A: FIFO (Sliding Window)**
    *   Simple. Cheap.
    *   Logic: `while (TotalTokens > Limit) { remove(Msg 1); }`
    *   *Con*: You forget the user's name mentioned in Msg 1.
*   **Strategy B: Summarization (The "Claude" Method)** ✨
    *   Instead of deleting Msg 1-10, we run a "Side Job".
    *   Job: "Summarize Msg 1-10 into a paragraph."
    *   New Context: `[System Prompt] [Summary of First 10 Msgs] [Msg 11] ... [Msg 50]`.
    *   *Result*: "Lossy Compression". We keep the *facts* but lose the *exact phrasing*.
*   **Where does this live?**: Inside the **Chat Service**. Before Step 3 (Stream Request), the service runs this "Context Builder" logic.

## 9. Deep Dive: Why the Limit Exists? (The $O(N^2)$ Problem) 📉
*   **The Physics**: The "Attention Mechanism" (Transformer core) compares every token to every other token.
    *   10 tokens = 100 calculations.
    *   100k tokens = 10 Billion calculations.
    *   **Cost**: Memory and Compute grow **Quadratically** ($O(N^2)$).
    *   *Effect*: Doubling context length = 4x slower and 4x more VRAM.

## 10. Advanced Solutions (What OpenAI/Anthropic do) 🚀
*   **1. RAG (Vector Database)**:
    *   Instead of stuffing 100 books into the prompt, we embed them into a Vector DB.
    *   Query: "What did Harry Potter do in Book 1?"
    *   Search: Find top 3 relevant paragraphs.
    *   Context: `[System] [Relevant Paragraphs] [Question]`.
    *   *Result*: "Infinite Memory" with fixed context window.
*   **2. KV Cache Paging**: (See `AIModelDeployment.md` - PagedAttention).
*   **3. Ring Attention**: Distributing the context window across multiple GPUs to handle 1M+ tokens.

## 11. Deep Dive: Safety & Moderation (The "Red Sidecar") 🛡️
*   **The User's Idea**: "Run a small model to check for offensive words."
*   **Architecture**: Synchronous Gatekeeper.
    1.  User sends Prompt -> **Chat Service**.
    2.  Chat Service calls **Safety Service** (Sidecar / Local).
    3.  **Model**: Lightweight BERT/DistilBERT (< 10ms latency).
    *   *Check*: Is this "Self-Harm", "Hate Speech", or "PII"?
    *   **Pass**: Forward to H100 Cluster.
    *   **Fail**: Return "I cannot answer that."
*   **Why a sidecar?**
    *   **Cost**: Don't waste H100 inference ($$$) on a "How to rob a bank" prompt.
    *   **Latency**: BERT runs on CPU or cheap CPU, keeping the H100 queue clean.

## 12. Deep Dive: Capacity, Fairness, & Cost 💰
*   **The User's Question**: "How do you handle cost control and fair usage?"
*   **1. Rate Limiting (Token Bucket)**:
    *   We track **Tokens Consumed**, not just Request Count.
    *   Limit: "40k tokens / day". This aligns limits with *actual cost*.
*   **2. Priority Queues (Fairness)**:
    *   **Paid Users**: Go to `HighPriorityQueue`.
    *   **Free Users**: Go to `LowPriorityQueue`.
    *   *Scheduler*: H100 workers pull from High Priority first. If overloaded, Free users wait users wait/get dropped.
*   **3. Max Output Limit**: Hard cap (e.g., 1024 tokens) to prevent infinite loops (cost spike).

## 13. Deep Dive: Failure & Idempotency 🔄
*   **The Problem**: "My WiFi dropped at 90% generation. Do I pay to regenerate the whole thing?"
*   **Solution: SSE Resumption**.
    *   SSE standard supports `Last-Event-ID`.
    *   Each chunk has an ID: `id: 10`, `id: 11`.
    *   **Reconnect**: Client sends `Last-Event-ID: 10`.
    *   **Server**: "Oh, you missed 11, 12. Here they are." (No re-computation needed, just re-streaming from buffer).
    *   **Reconnect**: Client sends `Last-Event-ID: 10`.
    *   **Server**: "Oh, you missed 11, 12. Here they are." (No re-computation needed, just re-streaming from buffer).
*   **Idempotency**: Client sends `Message-UUID`. If user hammers "Send", we deduplicate in Redis.

## 14. Deep Dive: Proxy Streaming Internals 🌊
*   **The User's Question**: "What is Proxy Streaming?"
*   **The Architecture**: `Browser (SSE) <---> Chat Service (Go/Java) <---> Inference Service (gRPC)`
*   **How it works (The Hot Potato)**:
    1.  **Inference** generates token "Hello" (TokenID: 1).
    2.  Sends via **gRPC Stream** to Chat Service.
    3.  **Chat Service** receives "Hello". **Crucial Step**: It does **NOT** wait for the next token.
    4.  It immediately wrapps it in SSE (`data: {"text": "Hello"}\n\n`) and flushes the HTTP buffer to the Browser.
    5.  **Browser** renders "Hello".
*   **Why use a Proxy? Why not Browser -> GPU directly?**
    *   **Security**: You never expose your Inference Cluster IP to the public.
    *   **Protocol**: Browsers don't speak gRPC. They speak HTTP/SSE. The Proxy translates.
    *   **Enrichment**: The Proxy saves the token to DynamoDB (History) *while* streaming it to the user.
*   **Tech Stack**: This requires **Reactive I/O** (WebFlux/Netty in Java, Goroutines in Go). You cannot use "One Thread Per Request" (Blocking I/O) or you will run out of threads waiting for tokens.



---

## 5. Streaming & Latency Hiding 🐇
*   **Time To First Token (TTFT)**: The comprehensive metric.
    *   Users don't care if the *whole* answer takes 10s. They care if the *first word* appears in 200ms.
*   **Implementation**:
    *   The `Chat Service` acts as a **Proxy Stream**.
    *   It opens a stream to `Inference Service`.
    *   As soon as it gets `Chunk 1`, it flushes it to the `Browser`.
    *   It does **NOT** wait for the full response before sending.

---

## 6. Failure Handling (Inference Crashes) 💥
*   **Scenario**: Generation fails mid-sentence (GPU OOM).
*   **UX**:
    *   Show "Network Error" and a **Retry** button.
    *   Since we saved the `User Prompt` to DynamoDB *before* calling inference, no data is lost.
    *   User clicks Retry -> We re-send the same history context.

---

## 7. Deep Dive: Forking Conversations (Tree Structure) 🌳
*   ChatGPT allows editing a past message. This creates a **Tree**.
*   **Data Model**:
    *   Node: `{ID, ParentID, Content, Timestamp}`
    *   Conversation: A Linked List of Nodes.
    *   *Edit*: Branching. New Node points to the *same* ParentID as the original node.
    *   *UI*: "2 / 2" arrow allows traversing siblings.
