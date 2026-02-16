# System Design: Experimentation Platform (A/B Testing at Scale) 🧪

**Level**: Principal Engineer / Staff+
**Scope**: Design the "Science Engine" that powers data-driven decisions. This sits *on top* of the Feature Flag Service.

---

## 1. Requirements & Constraints 📉

### 1.1 The "Whys"
*   **Feature Flag Service**: Answers "Is this user in Group A or B?" (Assignment).
*   **Experimentation Platform**: Answers "Did Group B buy more stuff than Group A?" (Analysis).

### 1.2 Functional Requirements
*   **Experiment Configuration**: Define metrics (Primary: "Revenue", Secondary: "Latency", Guardrail: "Unsubscribes").
*   **Attribution**: Link a user's *exposure* to a feature (saw the button) to their *conversion* (clicked buy 3 days later).
*   **Statistical Engine**: Calculate Significance (P-Value), Confidence Intervals, and Power.
*   **Auto-Shutoff**: Automatically kill experiments that tank the Guardrail Metrics (e.g., app crashes).

### 1.3 Scale
*   **Assignments**: 1B/day (High volume).
*   **Conversions**: 100M/day.
*   **Processing Latency**: T+1 Day (Batch) is standard. T+1 Hour (Streaming) is "Premium".

---

## 2. Architecture: The "Attribution Pipeline" 🌪️

We join two massive streams of data: **Exposures** (Assignment) and **Outcomes** (Events).

```mermaid
graph TD
    subgraph "The App (Sources)"
        Client[Mobile/Web SDK]
        Server[Backend Service]
    end

    subgraph "Ingestion Layer"
        KafkaAssign["Topic: Assignments"]
        KafkaMetric["Topic: Business Events"]
    end

    subgraph "Processing Core (Spark/Flink)"
        Attribution["Attribution Engine (Joiner)"]
        StatsEngine["Statistical Calculator"]
    end

    subgraph "Storage & Serving"
        DataLake[("Data Lake (Iceberg)")]
        ResultDB[("Results DB (Postgres)")]
        Dashboard[Experiment UI]
    end

    Client -->|"Log: User assigned 'Blue'"| KafkaAssign
    Server -->|"Log: User paid $50"| KafkaMetric

    KafkaAssign --> Attribution
    KafkaMetric --> Attribution

    Attribution -->|"User X: {Group: B, Rev: $50}"| DataLake
    DataLake --> StatsEngine
    StatsEngine -->|"Lift: +5% (p=0.04)"| ResultDB
    ResultDB --> Dashboard
```

---

## 3. Deep Dive: The Attribution Problem 🕵️

How do we credit a purchase to an experiment?

### 3.1 The "Attribution Window"
*   **Constraint**: User sees button (T=0). User buys (T=5 days).
*   **Logic**:
    1.  User enters Experiment `Checkout_Color` (Group B) on Monday.
    2.  User buys on Wednesday.
    3.  **Attributed?** YES (Within 7-day conversion window).
    4.  User buys again next Friday.
    5.  **Attributed?** NO (Outside window).

### 3.2 The Join Logic (Spark)
This is a massive **Stateful Join**.
*   **Map**: Key by `UserID`.
*   **Reduce**:
    *   List of `Exposures`: `[(Exp1, T1), (Exp2, T2)]`
    *   List of `Events`: `[(Purchase, T3)]`
    *   **Algorithm**: For each Event, find the *most recent* Exposure that matches the attribution logic.

---

## 4. Deep Dive: The Statistical Engine (The Math) 📐

We don't just count clicks. We calculate probability.

### 4.1 T-Test & Sequential Testing
*   **T-Test (Standard)**: Valid *only* if you look at the result **once** at the end.
*   **The "Peeking" Problem**: Product Managers look at the dashboard every hour. If you use standard T-Test, your "False Positive" rate skyrockets to 30% because of randomwalk.
*   **Solution**: **Sequential Probability Ratio Test (mSPRT)**.
    *   Allows "Continuous Peeking". The P-Value boundaries tighten as sample size grows. Also used by Optimizely/Statsig.

### 4.2 Sample Ratio Mismatch (SRM) - The "Canary" 🐤
*   **Issue**: You configured 50/50 split.
*   **Reality**: You got 50,000 users in A and 40,000 in B.
*   **Diagnosis**: This is an **SRM**. It means there is a BUG.
    *   *Example*: Variant B crashes the app immediately. The logging code never fires.
    *   *Action*: The Platform must **Auto-Fail** this experiment. The results are invalid.

---

## 6. Core API & Data Models 💻

### 6.1 Experiment Config (YAML/JSON)
Defining *what* we measure.

```json
{
  "experiment_id": "checkout_v2",
  "owner": "growth_team",
  "assignment_unit": "user_id",
  "metrics": [
    {
      "name": "revenue_per_user",
      "type": "sum",
      "event_name": "checkout_success",
      "value_field": "amount_cents"
    },
    {
      "name": "latency_p99",
      "type": "guardrail",
      "max_threshold": 200
    }
  ]
}
```

### 6.2 The Result Schema (Postgres)
What the dashboard reads.

```sql
CREATE TABLE experiment_results (
    experiment_id text,
    variant_id text, -- 'control', 'treatment'
    date date,
    
    -- Population
    users_exposed bigint,
    
    -- Metrics
    metric_name text,
    metric_value double, -- Mean
    metric_variance double,
    
    -- Stats
    lift_percent double,
    p_value double,
    confidence_interval_low double,
    confidence_interval_high double,
    
    is_statistically_significant boolean
);
```

---

## 7. Principal Extension: Variance Reduction (CUPED) 🧠

How do we run experiments **faster**?

### 7.1 The Problem
To detect a 1% lift, you might need 1 Million users (2 weeks). Startups die waiting for results.

### 7.2 CUPED (Controlled-Experiment Using Pre-Experiment Data)
*   **Insight**: Users have "Pre-Existing Bias". High spenders today were likely high spenders yesterday. This "noise" hides the experiment signal.
*   **Method**:
    *   We query the user's spend from the *week before* the experiment ($X_{pre}$).
    *   We adjust the experiment outcome ($Y$) by removing the correlation with prep.
    *   $Y_{adjusted} = Y - \theta (X_{pre} - \mu_{X})$
*   **Result**: Reduces variance by ~50%. You can reach statistical significance with **half the users** (or half the time).

---

## 8. Summary for the Interview
1.  **Separate Concerns**: Assigner (Feature Flags) vs Analyzer (Exp Platform).
2.  **The "Silent Killer"**: Talk about **SRM (Sample Ratio Mismatch)**. It's the #1 reason experiments fail technically.
3.  **Speed**: Mention **CUPED**. It shows you know Principal-level optimization techniques.
