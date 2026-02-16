# System Design Interview Guide: Online Chess (Real-Time Gaming)

This guide covers the design of a **Low-Latency Game Platform** (like Chess.com, Lichess, or Zynga).
This is a "Stateful Session & Matchmaking" problem.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Gameplay**: 1v1 Chess. Real-time move updates.
*   **Matchmaking**: Find an opponent of similar skill (Elo Rating) in < 5s.
*   **Game Clock**: Accurate timing (Bullet Chess: 1 min per side).
*   **Spectating**: Friends can watch live games.
*   **Validation**: Server must reject illegal moves (prevent cheating).

### Non-Functional Requirements
*   **Latency**: Moves must feel instant (< 100ms).
*   **Consistency**: The board state must be strictly ordered (Move 1 -> Move 2).
*   **Concurrency**: 100,000 active games (200k players). 500k spectators.

---

## 2. API Design 🔌
(Hybrid: HTTP for Lobby, WebSocket for Game)

### A. Lobby API (HTTP)
*   **POST /v1/matchmaking/find**: `{"mode": "blitz", "rating": 1500}`
*   **Response**: `{"ticket_id": "tkt_123"}` (Async Polling)
*   **GET /v1/matchmaking/status/{ticket_id}**:
*   **Response**: `{"status": "found", "server_ip": "10.0.0.5", "room_id": "game_99"}`

### B. Game Protocol (WebSocket)
*   **Connect**: `ws://10.0.0.5/game/{room_id}?token=...`
*   **Events (Client -> Server)**:
    *   `move`: `{"from": "e2", "to": "e4", "promotion": "q"}`
    *   `resign`: `{}`
*   **Events (Server -> Client)**:
    *   `game_state`: `{"fen": "rnbqk...", "white_clock": 59.9, "black_clock": 60.0}`

---

## 3. Core Design Decision: Stateful Game Server 🎮
You cannot play chess over REST API (Stateless).
*   **Stateless**:
    *   Load Board from DB -> Validate Move -> Save to DB.
    *   *Problem*: Too slow. Race conditions. DB thrashing.
*   **Stateful (The Winner)**:
    *   The entire Game Object (White, Black, Board, Clocks) lives in **RAM** on the Game Server.
    *   Players connect via **WebSocket** to that specific server.
    *   *Benefit*: Microsecond move validation. No DB hits during the game.

---

## 3. High-Level Architecture

### The Components
1.  **Lobby Service**: Handles REST APIs (Login, Leaderboard).
2.  **Matchmaker**: The "Broker". Pairs players and assigns them to a Game Server.
3.  **Game Server Cluster**: Stateful Node.js/Go servers. Each holds ~1000 active games.
4.  **Redis (Session)**: Which Game Server is User A on?
5.  **DB (Postgres)**: Permanent game history (PGN).

### Architecture Diagram

```mermaid
graph TD
    subgraph "Clients"
        P1[Player 1]
        P2[Player 2]
    end
    
    subgraph "Lobby & Matching"
        LB[Load Balancer]
        API[Lobby Service]
        Match[Matchmaker Service]
        Queue[("Redis List<br/>(Elo Pools)")]
    end
    
    subgraph "Game Cluster (Stateful)"
        GS1["Game Server 1<br/>(Game A: P1 vs P2)"]
        GS2["Game Server 2"]
    end
    
    subgraph "Persistence"
        DB[("Postgres (History)")]
        Redis[("Redis (Pub/Sub)")]
    end
    
    P1 -->|"1. 'Find Game'"| API
    API -->|"2. Add to Pool"| Queue
    
    Match <-->|"3. Poll & Pair"| Queue
    Match -->|"4. Reserve Room"| GS1
    Match -->|"5. Return IP: GS1"| P1
    
    P1 <-->|"6. WS Connect"| GS1
    P2 <-->|"6. WS Connect"| GS1
    
    GS1 -->|"7. Game Over"| DB
```

---

## 4. The Matchmaker (Staff Level) 🤝
How do we match 100k players efficiently?
**Naive**: `SELECT * FROM waiting_players WHERE elo BETWEEN my_elo-50 AND my_elo+50`. (Slow SQL table scan).

### Strategy: Bucketed Pools
1.  **Buckets**: We create Redis Lists for Elo ranges.
    *   `Pool_800` (Beginners)
    *   `Pool_1500` (Intermediate)
    *   `Pool_2500` (Grandmasters)
2.  **Expansion**:
    *   User A (Elo 1550) enters `Pool_1500`.
    *   Worker polls `Pool_1500`. Finds User B (1540). **Match!**
    *   *Timeout*: If User A waits 5s, we add them to `Pool_1400` and `Pool_1600` (Expanding Search).

---

## 5. The Clock Problem (Lag Compensation) ⏰
Online chess has network lag.
*   **Scenario**:
    *   Server Time: 10:00:00.
    *   User moves at 10:00:01 (Client Time).
    *   Message arrives at 10:00:02 (Server Time).
*   **Who is right?**
    *   If we trust the Client -> Users can hack the client to freeze time. **NEVER trust the client.**
    *   If we trust the Server -> Users lose 1 second per move due to lag. Unfair.

### Solution: Lag Compensation
1.  Server measures `Ping` continuously (e.g., 200ms).
2.  When move arrives at `t=2`, Server calculates: `RealTime = ArrivalTime - (Ping / 2)`.
3.  Server credits back 100ms.
4.  **Hard Limit**: Max lag compensation = 500ms. If your internet is terrible, you lose time. We must prevent "Lag Switch" cheating.

---

## 6. Spectating (Fan-Out) 👀
Magnus Carlsen is playing. 50,000 people want to watch.
*   **Problem**: `GameServer-1` cannot handle 50k WebSocket connections. It needs CPU for the chess engine.
*   **Solution**: **Socket Relays (CDN style)**.
    1.  `GameServer-1` sends move "e4" to **Redis Pub/Sub**.
    2.  **Relay Servers** (Stateless) subscribe to the channel.
    3.  50k Spectators connect to Relay Servers.
    *   *Result*: Players are isolated from Spectators.

---

## 7. Move Validation & Storage ♟️
*   **Validation**: The Server runs a lightweight Chess Engine (e.g., `chess.js`).
    *   Checks: "Is it White's turn?", "Is this move legal?", "Is the King in check?".
*   **Storage (PGN)**:
    *   During game: Moves stored in RAM (List).
    *   End of game: Flush strict **PGN String** (`1. e4 e5 2. Nf3...`) to Postgres.
    *   *Why Postgres?* Relational data is perfect for "List my games where I played the Sicilian Defense".

## 8. Deep Dive: Server Crashes (What if GS1 dies?) 💀
*   **Scenario**: `GameServer-1` power failure. 1,000 active games in RAM are lost.
*   **Strategy A (Daily Chess)**: Critical moves are written to Redis/DB on every turn. Users can reconnect to a new server and resume.
*   **Strategy B (Bullet/Blitz)**: **Abort**.
    *   Speed chess is about "flow". A server crash = 5 minute pause = Game ruined anyway.
    *   **Action**: The Lobby Service detects GS1 is down. It sends a push notification to all 2,000 players: *"Server Error. Game Aborted. No Rating Points Lost."*
    *   *Reasoning*: Prioritize UX and Freshness over complex recovery.

## 9. Deep Dive: The Clock & Lag Compensation ⏳
*   **The User's Idea**: "Grace Period".
    *   If my clock hits 0:00, but I made a move at 0:00.1, the server should accept it if it arrives at 0:00.3.
*   **The Algorithm**:
    *   Server maintains `LastPing` for every user (e.g., 200ms).
    *   **Arrival Time** (`T_Arrive`): When the move hits the Server.
    *   **Adjusted Time**: `T_Actual = T_Arrive - (LastPing / 2)`.
    *   *Example*:
        *   User has 0.1s left.
        *   Moves at 0.05s left.
        *   Packet takes 0.1s to travel. Arrives at -0.05s (Flag fall).
        *   Server calc: `(-0.05) - (0.2 / 2) = (-0.05) - 0.1 = ... wait.`
    *   Actually, we subtract lag from the *elapsed time* charged to the user.
*   **The Cap**: We allow a max "Grace" (Lag Comp) of **500ms**.
    *   *Why?* If we allowed 5s, a cheater could unplug their router ("Lag Switch"), think for 5s, plug it back in, and claim "Lag".


