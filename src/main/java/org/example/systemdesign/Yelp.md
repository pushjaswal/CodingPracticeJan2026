# System Design Interview Guide: Yelp (Proximity Service) 📍

This guide covers the design of a **Location-Based Search Engine**.
This is a "Geospatial Indexing & Read Scaling" problem.

---

## 1. Requirements Clarification

### Functional Requirements
*   **Search**: User searches "Coffee" near "Current Location".
*   **Add Place**: owner adds a new business.
*   **View Details**: User views reviews, photos, and ratings.
*   **Reviews**: Users can write reviews.

### Non-Functional Requirements
*   **Latency**: Extremely low for search (< 200ms).
*   **High Read Scalability**: 100M Daily Active Users. High Read:Write ratio (1000:1).
*   **Availability**: Partition tolerance is key (CAP theorem -> AP). It's okay if a new review takes 5 mins to appear in search.

---

## 2. API Design 🔌
We use **REST** for external clients (Mobile/Web) and **gRPC** for internal service-to-service communication.

### A. Search Places
*   **Endpoint**: `GET /v1/places/search`
*   **Parameters**:
    *   `lat`: Double (Required)
    *   `lon`: Double (Required)
    *   `radius`: Integer (in meters, default 5000)
    *   `query`: String (e.g., "coffee")
    *   `category`: String (Enum: RESTAURANT, SVC, etc.)
    *   `limit`: Integer (Pagination)
    *   `offset`: Integer (Pagination)
*   **Response**: `200 OK`
    ```json
    {
      "places": [
        {
          "id": "biz_123",
          "name": "Joe's Pizza",
          "rating": 4.5,
          "distance": 350
        }
      ],
      "next_page_token": "abc..."
    }
    ```

### B. Add Business
*   **Endpoint**: `POST /v1/businesses`
*   **Request**:
    ```json
    {
      "name": "Joe's Pizza",
      "lat": 40.7128,
      "lon": -74.0060,
      "category": "RESTAURANT"
    }
    ```

### C. Add Review
*   **Endpoint**: `POST /v1/businesses/{id}/reviews`
*   **Request**:
    ```json
    {
      "user_id": "user_999",
      "rating": 5,
      "comment": "Great crust!"
    }
    ```

---

## 3. High-Level Architecture

### Diagram
```mermaid
graph TD
    subgraph "Clients"
        App[Mobile App]
        Web[Web Browser]
    end
    
    subgraph "Edge / Load Balancing"
        LB[Load Balancer]
        CDN["CDN - Static Assets (Images)"]
    end
    
    subgraph "Search Plane (Read-Heavy)"
        LBS[Location Based Service]
        Cache["Redis Cluster - QuadTree/Geohash"]
        ES[Elasticsearch - Search Index]
    end
    
    subgraph "Data Plane (Source of Truth)"
        BizSvc[Business Service]
        DB["Primary DB - MySQL/Postgres"]
        ReviewSvc[Review Service]
    end

    %% Flow: Search
    App -->|"1. Search: 'Pizza', Lat/Lon"| LB
    LB --> LBS
    LBS -->|"2. Check Cache (Geohash)"| Cache
    Cache -.->|"Hit"| LBS
    Cache -.->|"Miss"| LBS
    LBS -->|"3. Query (Geo + Text)"| ES
    
    %% Flow: Add Business
    Web -->|"4. Add Business"| LB
    LB --> BizSvc
    BizSvc -->|"5. Write"| DB
    BizSvc -.->|"6. Async Sync"| ES
    
    %% Flow: Static
    App -.->|"7. Fetch Images"| CDN
```

---

## 3. Deep Dive: Geospatial Indexing 🗺️

### The Problem
*   SQL: `SELECT * FROM places WHERE lat BETWEEN x AND y` is too slow (O(N) or poor B-Tree performance on 2D data).
*   We need a way to **linearize** 2D space into 1D for fast lookup.

### Option A: Geohashing
*   **Concept**: Divide world into a grid. Each cell is a string.
*   **Format**: `dr5r9` (New York). Longer string = higher precision.
*   **Pros**: Simple string prefix matching. Good for caching (`Redis GET dr5r9`).
*   **Cons**: **Boundary Issue**.
    *   **The Problem**: Geohash is a grid. If you are standing at the edge of cell `dr5...` (New York), the coffee shop 1 meter away might be in cell `dr6...`.
    *   **Lexical Mismatch**: `dr5` and `dr6` share the prefix `dr`, but `dr5` and `dq5` (West) share no common prefix length, even if touching.
    *   **The Solution ("8 Neighbors")**: You cannot just query `WHERE hash LIKE 'current%'`. You must calculate the 8 surrounding grid cells and query for *all 9* of them.
        *   `WHERE substring(hash, 0, 4) IN ('dr5r', 'dr5q', 'dr5w', ...)`

### Option B: QuadTrees (Recommended) 🌳
*   **Concept**: Recursively divide the map into 4 quadrants.
*   **Adaptive**: If a quadrant has too many nodes (> 500 places), split it again.
*   **Memory**: Stored in-memory.
*   **Pros**: Handles **Density** well. Time Square gets small squares; Wyoming gets huge squares.
*   **Cons**: Hard to implement distributed updates (Re-balancing the tree).

### Option C: Google S2 (The Standard)
*   **Concept**: Hilbert Curves. Maps 2D points to 64-bit integers.
*   **Pros**: Preserves locality better than Geohash.

---

## 4. Deep Dive: Search Ranking ⭐️
*   **Query**: "Pizza"
*   **Factors**:
    1.  **Distance**: How close is it?
    2.  **Relevance**: Does description match "Pizza"?
    3.  **Popularity**: 4.8 stars vs 3.2 stars.
*   **Architecture**:
    *   **Elasticsearch** is built for this.
    *   Query: `BoolQuery(Must: "Pizza", Filter: GeoDistance(5km), Buffer: Popularity)`.
    *   **Latency**: If ES is slow, use the **LBS (Redis)** to just get IDs of nearby places, then hydrate data from DB.

---

## 5. Deep Dive: Scaling & Hotspots 🔥
*   **Scenario**: Everyone searches "Times Square" on New Year's Eve.
*   **Problem**: The "Times Square" shard gets overloaded.
*   **Solution**: **Replica Sharding + Caching**.
    *   Cache the search result for popular Geohashes in Redis.
    *   If `Geohash(TimesSquare)` is hot, replicate it across multiple Redis nodes.

---

## 6. Deep Dive: Data Consistency (SQL vs Index) 🔄
*   **Source of Truth**: MySQL/Postgres. Durable, ACID.
*   **Search View**: Elasticsearch. Fast, text-heavy.
*   **Sync**:
    *   Do NOT dual-write (Application calls DB then ES). You will have inconsistencies.
    *   **Use CDC (Change Data Capture)**.
    *   DB -> Debezium -> Kafka -> ES.
    *   Ensures "Eventual Consistency" (1-2 seconds lag).
