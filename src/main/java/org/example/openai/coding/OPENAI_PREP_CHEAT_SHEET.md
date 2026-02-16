# OpenAI Principal-Level Coding Prep - Cheat Sheet

## Problems Solved

### 1. GPU Credit Manager
**File:** `cleanup/practice/GPUCreditManager.java`
**Concept:** Time-ordered credit billing
**Key Data Structure:** `TreeMap<Long, Credit>` for expiration ordering
**Pattern:** Process oldest credits first, handle partial consumption

---

### 2. Cluster Node (Distributed Convergecast)
**File:** `cleanup/practice/ClusterNodeDistributed.java`
**Concept:** Distributed tree node counting via message passing
**Key Pattern:** Convergecast - leaves respond first, parents aggregate
**Edge Cases:** Duplicate requests (idempotency via requestId)

```java
// Leaf: respond immediately with count=1
// Internal: wait for all children, aggregate, respond to parent
pendingResponses = childrenIds.size();
subtreeCount += childCount;  // On each response
if (pendingResponses == 0) sendToParent(subtreeCount + 1);
```

---

### 3. Monster Battle
**File:** `cleanup/practice/monsterbattle/Battle.java`
**Concept:** Turn-based game with type effectiveness
**Parts:**
- Part 1: Basic alternating turns
- Part 2: Super effective (2x) / not very effective (0.5x)
- Part 3: Smart selection - pick monster dealing max damage

```java
record AttackChoice(Monster monster, int damage) {}
// Pick best attacker for current defender
```

---

### 4. Music Notation
**File:** `cleanup/practice/MusicNotation.java`
**Concept:** Convert beat patterns to musical notation
**Key Insight:** Group instruments by (startBeat, duration)

```java
// Map<startBeat, Map<duration, List<instruments>>>
Map<Integer, Map<Integer, List<String>>> notesByBeat = new TreeMap<>();
```

---

### 5. In-Memory Database (SQL-like)
**File:** `coding/sql/DatabaseII.java`
**Concept:** Indexed queries with AND/OR, ORDER BY
**Key Data Structures:**
- Storage: `Map<Table, Map<RowID, Map<Col, Value>>>`
- Index: `Map<Table, Map<Col, NavigableMap<Value, Set<RowID>>>>`

**Key Operations:**
```java
// Range queries via NavigableMap
colIndex.tailMap(value, false)  // >
colIndex.headMap(value, true)   // <=

// AND = intersection: resultSet.retainAll(matchingRows)
// OR  = union:        resultSet.addAll(matchingRows)
```

---

### 6. Plant Epidemic Simulation
**File:** `coding/epidemic/PlantEpidemic.java` & `SparseEpidemic.java`
**Concept:** Grid-based disease spread simulation
**Parts:**
- Part 1: Basic spread (T neighbors to infect)
- Part 2: Immune plants
- Part 3: Infected → Immune after D days
- Part 4: **Sparse grid for billions of cells**

**Key Insight (Part 4):** Only track infected cells + frontier
```java
Set<Long> infected = new HashSet<>();
Map<Long, Integer> candidates = new HashMap<>();  // Frontier
// encode(row, col) = (row << 32) | col
```

---

### 7. Version Checker
**Concept:** Find earliest supporting version, detect non-monotonic patterns
**Key Operations:**
```java
// Semantic version comparison
int[] parts = version.split("\\.");
// Compare numerically, not lexicographically!

// Part 2: Detect support ranges, contradictions
// Support may NOT be monotonic (feature deprecated in v3.0)
```

---

### 8. Path Resolver (cd command)
**Concept:** Unix path resolution with symlinks
**Key Data Structure:** Stack for path components

```java
Deque<String> stack = new ArrayDeque<>();
for (String part : path.split("/")) {
    if (part.equals("..")) stack.pollLast();
    else if (!part.isEmpty() && !part.equals(".")) stack.addLast(part);
}
```

**Part 2 Edge Cases:**
- Circular symlinks → detect with visited set
- Chained symlinks → follow recursively

---

### 9. Social Graph with Snapshots
**File:** `coding/snapshot/SocialGraph.java`
**Concept:** Follow system with point-in-time queries
**Parts:**
- Part 1: follow/unfollow/snapshot/isFollowing
- Part 2: getFollowers/getFollowees by snapshot
- Part 3: Friend-of-friend recommendations

**Critical:** Deep copy for snapshots!
```java
// WRONG: new HashMap<>(followees) - shallow copy of Sets!
// RIGHT:
Map<Integer, Set<Integer>> copy = new HashMap<>();
for (var entry : followees.entrySet()) {
    copy.put(entry.getKey(), new HashSet<>(entry.getValue()));
}
```

**Recommendation Algorithm:**
```java
// For each friend, get their followees
// Count occurrences, exclude already-followed
// Return top-k by count
candidateCounts.merge(candidate, 1, Integer::sum);
```

---

## Common Patterns

| Pattern | When to Use | Example |
|---------|-------------|---------|
| `TreeMap` / `NavigableMap` | Range queries, ordered data | Database indexes, credit expiration |
| `Set<Long>` with encoding | Sparse 2D grids | `(row << 32) \| col` |
| Deep copy | Snapshots, immutability | Copy nested collections at each level |
| `merge()` | Counting occurrences | `map.merge(key, 1, Integer::sum)` |
| `computeIfAbsent()` | Lazy initialization | `map.computeIfAbsent(k, x -> new HashSet<>())` |
| Convergecast | Distributed aggregation | Leaves up, aggregate at each level |
| Stack for paths | Path normalization | Push dirs, pop on `..` |

---

## Key Java Idioms

```java
// Range queries
navigableMap.tailMap(val, inclusive)  // >= or >
navigableMap.headMap(val, inclusive)  // <= or <

// Set operations
set1.retainAll(set2)  // Intersection (AND)
set1.addAll(set2)     // Union (OR)

// Sorting with comparator
list.sort((a, b) -> b.count - a.count);  // Descending

// Stream min/max
set.stream().min(Comparator::compare).orElse(null);
```

---

## Files Created

```
src/main/java/org/example/openai/
├── cleanup/practice/
│   ├── GPUCreditManager.java
│   ├── ClusterNodeDistributed.java
│   ├── MusicNotation.java
│   └── monsterbattle/
│       ├── Battle.java
│       ├── Monster.java
│       ├── Team.java
│       └── BattleOutcome.java
└── coding/
    ├── sql/DatabaseII.java
    ├── epidemic/
    │   ├── PlantEpidemic.java
    │   └── SparseEpidemic.java
    └── snapshot/
        └── SocialGraph.java
```
