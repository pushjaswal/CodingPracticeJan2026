# System Design: Real-Time Speech Translation Service 🗣️🌍

**Level**: Principal Engineer / Staff+
**Scope**: Design a system that translates voice conversation in real-time (e.g., Geico Claims Agent speaking English <-> Customer speaking Spanish).

---

## 1. Requirements & Constraints 📉

### 1.1 Functional Requirements
*   **Live Translation**: Audio in (Language A) -> Audio out (Language B) with minimal delay.
*   **Directionality**: Bi-directional (Duplex). Both parties speak.
*   **Context**: Must handle insurance terminology ("Deductible", "Liability") accurately.
*   **Transcript**: Produce a text log of the conversation for audit.

### 1.2 Non-Functional Requirements
*   **Latency**: **< 2 seconds** End-to-End (E2E).
    *   *Breakdown*: ASR (1s) + MT (200ms) + TTS (Start playback < 500ms).
*   **Concurrency**: 10,000 concurrent calls.
*   **Resilience**: Network dropouts should not kill the session. Auto-reconnect.

---

## 2. Architecture: The Streaming Pipeline 🚇

We cannot wait for the sentence to finish. We must stream.

### 2.1 Deep Dive: Why gRPC? (Streaming & Typing) 📡

To achieve < 2s latency, we cannot use REST/JSON.

#### A. gRPC Bidirectional Streaming
*   **The Problem with REST**:
    *   REST is "Unary" (1 Request -> 1 Response).
    *   To send 10 seconds of audio, you'd have to chop it into 50 requests (one every 200ms).
    *   Overhead: Each request has HTTP Headers + TCP Handshake.
*   **The gRPC Solution**:
    *   **Single Connection**: We open ONE TCP connection.
    *   **Streaming**: We push audio chunks continuously (`AudioPacket`) without waiting for a server response.
    *   **Full Duplex**: The Server pushes `TranslationPacket` back *whenever it wants* (e.g., mid-sentence), independently of client uploads.

#### B. Robust Typing (Protobuf vs JSON)
*   **The Problem with JSON**:
    *   Loose typing: "Is `audio_data` a base64 string or byte array?"
    *   Slow parsing: Parsing textual JSON is CPU heavy.
*   **The Protobuf Solution**:
    *   **Contract First**: We define `.proto` files (The "Schema").
    *   **Binary format**: `audio_chunk = 2` sends raw bytes on the wire. No Base64 encoding needed (Save 33% bandwidth).
    *   **Strict Types**: If Client sends a String where an Int is expected, the code **won't even compile**. This prevents "Runtime Surprises" in production.

### 2.2 System Diagram

```mermaid
graph TD
    subgraph "Clients"
        Agent["Claims Agent (English)"]
        Customer["Customer (Spanish)"]
    end

    Agent & Customer -->|"gRPC Stream"| LB

    subgraph "Edge Layer"
        LB["L4 Load Balancer"] --> Gateway["Stream Gateway (Envoy + Go)"]
    end
    
    subgraph "Processing Pipeline (The Brain)"
        Gateway -->|"Stream Audio"| Orchestrator["Session Orchestrator"]
        
        Orchestrator -->|"1. Audio Chunks"| VAD["VAD (Voice Activity Detect)"]
        Orchestrator -->|"2. Speech"| ASR["ASR (Speech-to-Text)"]
        Orchestrator -->|"3. Text"| MT["MT (Translation Engine)"]
        Orchestrator -->|"4. Trans-Text"| TTS["TTS (Text-to-Speech)"]
        
        Orchestrator -->|"5. Log"| AuditDB[("Audit Log (Cassandra)")]
    end
    
    TTS -->|"6. Synced Audio"| Orchestrator
    Orchestrator -->|"7. Stream Back"| Gateway
```

---

## 3. Deep Dive: The Latency War (Streaming ASR) ⏱️

**ASR (Automatic Speech Recognition)** is the component that converts **Audio Waves** (Microphone input) into **Text** (Strings).

### 3.1 Batch vs Streaming ASR
*   **Batch ASR** (e.g., Siri Dictation): Records the *entire* sentence, waits for silence, uploads the file, and transcribes it. **Latency: 2-5s**. (Too slow for us).
*   **Streaming ASR** (e.g., Live Captions): Processes audio in 20ms "chunks" and guesses the text *while you are still speaking*. **Latency: ~200ms**.

### 3.2 connectionist Temporal Classification (CTC) / Transducer
*   **Model**: We use a **RNN-Transducer (RNN-T)**.
*   **Mechanism**:
    *   Input: Stream of 20ms audio frames.
    *   Output: Symbol-by-symbol characters.
*   **Stability**: The model might output "The car i..." and then change it to "The carpet...".
    *   **Solution**: **Partial Results vs Final Results**.
    *   The UI shows "The car..." in gray (unstable). When the model is confident, it turns Black (Final).
    *   **Translation Trigger**: We only send *Finalized* chunks to the Translation Engine (MT) to avoid "Flickering Translations".

---

## 4. Deep Dive: "Simul-Trans" (Simultaneous Translation) 🧠

Humans translate *before* the sentence ends. Machines wait. How do we fix this?

### 4.1 The Wait-k Policy
*   **Standard MT**: Encoder-Decoder model (Transformer). Waits for full source sentence.
*   **Simul-MT**:
    *   **Wait-k**: Start generating target words after reading `k` source words.
    *   *Traffic*: "I am driving..." (Source) -> "Yo estoy..." (Target) immediately, before hearing "my car".
    *   *Risk*: If the verb comes last (German), the model guesses or waits.
    *   *Trade-off*: We tune `k=3` for Insurance ("Good enough accuracy, low latency").

---

## 5. Deep Dive: Barge-In (Interruption Handling) 🛑

If the Agent speaks while the Machine is translating the Customer, chaos ensues.

### 5.1 Server-Side VAD
*   The Orchestrator listens to the Agent's mic stream *continuously*, even while playing back the Customer's translation.
*   **Logic**:
    1.  Detect `Energy > Threshold` on Agent Mic.
    2.  **STOP** sending TTS packets (Cancel current playback).
    3.  **Flush** buffers.
    4.  Switch mode to "Listening to Agent".
*   *Why Server-side?*: Client-side VAD is faster but harder to update/tune across different devices (Phone vs Web).

---

## 6. Core API & Data Models 💻

### 6.1 gRPC Streaming Definitions
```protobuf
service Translator {
    // Bi-di stream: Audio In -> Audio Out
    rpc StreamTranslate(stream AudioPacket) returns (stream TranslationPacket);
}

message AudioPacket {
    oneof content {
        SessionConfig config = 1; // "En -> Es", "Policy#123"
        bytes audio_chunk = 2;    // 20ms PCM data
        VADEvent interrupt = 3;   // "I started speaking!"
    }
}

message TranslationPacket {
    string original_transcript = 1;
    string translated_transcript = 2;
    bytes audio_synthesis = 3; // MP3/Opus frame
    bool is_final = 4;
}
```

---

## 7. Principal Extension: Context-Aware Bias 🎯

Generic models fail on "Deductible" and "Comprehensive".

### 7.1 Class-Based Biasing (Contextual ASR)
*   **Input**: When the stream starts, we pass a list of `Hotwords`: `["Toyota", "Camry", "Deductible", "Premiums"]`.
*   **Mechanism**: The ASR Beam Search boosts the probability of these tokens.
*   **Result**: It hears "Camry" instead of "Can read".
*   **Infrastructure**: The `SessionConfig` loads these hotwords from the User's Policy Profile (Data Versioning System created previously!) before the call starts.

---

## 8. Summary for the Interview
1.  **Pipeline**: "I chained ASR -> MT -> TTS using gRPC streams to minimize overhead."
2.  **Latency**: "I used RNN-Transducers and Wait-k policies to achieve sub-sentence latency."
3.  **Domain**: "I injected Insurance Hotwords into the Beam Search to fix domain-specific errors."
