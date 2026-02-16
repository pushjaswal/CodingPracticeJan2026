# System Design: E-commerce Recommendation System 🛍️

**Level**: Principal Engineer / Staff+
**Scope**: Design the "You Might Also Like" and "Homepage Feed" for a massive e-retailer (or Insurance Cross-Sell Platform).

---

## 1. Requirements & Constraints 📉

### 1.1 Functional Requirements
*   **Homepage Feed**: Personalized list of items based on user history.
*   **Related Items**: "People who bought X also bought Y" (Item-to-Item).
*   **Real-Time Adaptation**: If I click "Sneakers", show me sneakers *immediately*, not tomorrow.
*   **Diversity**: Don't show 10 identical iPhones. Show cases/chargers too.

### 1.2 Non-Functional Requirements
*   **Latency**: **< 200ms** p99. This is critical for engagement.
*   **Throughput**: 50,000 requests/sec.
*   **Catalog Size**: 100 Million Items (Sparse).
*   **Freshness**: New products must be recommendable within minutes (Cold Start).

---

## 2. Architecture: The Funnel Strategy (Two-Tower) 🌪️

We cannot score 100M items for every user in 200ms. We use a **Funnel**.

```mermaid
graph TD
    User -->|"1. Get Feed"| API[Recs Gateway]
    
    subgraph "The Funnel"
        API -->|"2. Retrieve (100M -> 1k)"| Retrieval["Candidate Generation (ANN/Faiss)"]
        Retrieval -->|"3. Candidates"| Ranking["Ranking Layer (Deep Learning)"]
        Ranking -->|"4. Top 500"| ReRanking["Re-Ranking (Business Logic)"]
    end
    
    subgraph "Data & Training"
        UserEvents[User Clicks] -->|"Stream"| FeatureStore[("Feature Store (Redis)")]
        UserEvents -->|"Log"| Training["Offline Training (Spark)"]
        Training -->|"Embeddings"| VectorDB[("Vector DB (Milvus/Pinecone)")]
    end

    Retrieval -.->|"Query Vector"| VectorDB
    Ranking -.->|"Read Profile"| FeatureStore
    ReRanking -->|"5. Final List"| API
```

---

## 3. Deep Dive: Candidate Generation (Stage 1) 🔍

Goal: "Fast and Approximate". Find 1,000 relevant items from 100,000,000.

### 3.1 Collaborative Filtering vs. Embeddings
*   **Old School**: Matrix Factorization (ALS). Good but fails on "Cold Start".
*   **Principal Choice**: **Two-Tower Neural Network (Embeddings)**.
    *   **User Tower**: Inputs (History, Demographics) -> Output `Vector U` (64-dim).
    *   **Item Tower**: Inputs (Description, Image, Price) -> Output `Vector I` (64-dim).
    *   **Matching**: `Score = DotProduct(U, I)`.

### 3.2 Approximate Nearest Neighbors (ANN)
*   We can't do DotProduct 100M times.
*   **Tech**: **HNSW (Hierarchical Navigable Small World)** or **Faiss**.
*   **Mechanism**: We store Item Vectors in a Vector DB. At runtime, we generate the User Vector and ask the DB: "Give me the 1,000 nearest vectors."
*   **Speed**: 5ms.

---

## 4. Deep Dive: The Ranking Layer (Stage 2) 🧠

Goal: "Precise and Contextual". Order the 1,000 candidates by probability of click (pCTR).

### 4.1 The Model (Deep Learning Recommendation Model - DLRM)
*   We use a heavy model (XGBoost or Wide & Deep).
*   **Input Features**:
    1.  **User**: Age, Past CTR, "Did they click a shoe 5 mins ago?".
    2.  **Item**: Price, Inventory Count, "Is it on sale?".
    3.  **Context**: Time of day, Device type.
    4.  **Cross**: `User_Liked_Brand` X `Item_Brand`.

### 4.2 Real-Time Feature Store
*   Ranking needs **state**.
*   *Scenario*: User just added a "Tent" to cart.
*   *Action*:
    1.  Event `AddToCart(Tent)` -> Kafka -> Flink.
    2.  Flink updates Redis: `User:123:last_category = 'Camping'`.
    3.  Ranking Model reads Redis: "Oh, they like Camping now." -> Boosts Sleeping Bags.

---

## 5. Deep Dive: Re-Ranking (Business Logic) 👔

The model optimizes for *Clicks*, but the business runs on *Profit* and *Rules*.

1.  **Inventory Check**: Remove items with `count = 0`.
2.  **Diversity Filter**: Logic: `If top 5 items are all 'iPhone 13', delete items 2-5`.
3.  **Sponsored boosting**: Inject "Ads" into slots 3 and 7.
4.  **Bloom Filter (Deduplication)**:
    *   "Don't show items the user has already bought or seen 100 times."
    *   Use a Bloom Filter stored in User Profile to efficiently check "Seen It?".

---

## 6. Core API & Data Models 💻

### 6.1 Recommendation API
```protobuf
service RecsEngine {
    rpc GetRecommendations(RecsRequest) returns (RecsResponse);
}

message RecsRequest {
    string user_id = 1;
    Context context = 2; // HOMEPAGE, PRODUCT_DETAIL, CHECKOUT
    int32 limit = 3;
    
    // Privacy: Allow user to say "Don't use my history"
    bool incognito_mode = 4; 
}

message RecsResponse {
    repeated RecommendedItem items = 1;
    string attribution_token = 2; // For logging clicks later
}
```

### 6.2 Vector Schema (Milvus/Pinecone)
```json
{
  "id": "item_8923",
  "vector": [0.12, 0.98, ..., 0.05], // 64 floats
  "metadata": {
    "category": "shoes",
    "price_tier": "premium",
    "created_at": 1679800000
  }
}
```

---

## 7. Principal Extension: The "Feedback Loop" ↺

Systems degrade without training.

### 7.1 Online Learning (Bandits)
*   **Exploration vs Exploitation**:
    *   The model loves "Popular Items" (Exploitation). New items get 0 views.
    *   **Solution**: **Multi-Armed Bandit (Thompson Sampling)**.
    *   We allocate 5% of traffic to "Explore". We purposely show *new* or *uncertain* items to gather data.
*   **Continuous Training**:
    *   Kafka `ClickStream` topic -> Dumps to Data Lake (Iceberg).
    *   Airflow job runs hourly to retrain the "Item Tower" with new interactions.

---

## 8. Summary for the Interview
1.  **Funnel Architecture**: "I split the problem into Retrieval (Speed) and Ranking (Accuracy)."
2.  **Vector Search**: "I used Embeddings + ANN to solve the semantic matching problem."
3.  **Cold Start**: "I use exploration (Bandits) to ensure new inventory gets discovered."
