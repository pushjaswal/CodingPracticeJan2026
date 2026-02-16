# Rate Limiter & Concurrency Study Guide

## 1. The Core Algorithm: Token Bucket
*   **Analogy**: A bucket fills with water (tokens) at a constant rate. Requests take a cup of water. If empty, request is denied.
*   **Data**: `Capacity`, `Refill Rate`, `Last Refill Time`.

---

## 2. In-Memory Concurrency Strategies

### Strategy A: The Global Lock (Naive)
`synchronized` on the method.
*   **Pros**: Simple.
*   **Cons**: **Bottleneck**. 100 threads wait for 1 lock.

### Strategy B: Fine-Grained Locking (Our Solution) ✅
`synchronized(bucket)` on the user's bucket.
*   **Pros**: Scalable. User A doesn't block User B.
*   **Code**:
    ```java
    Bucket bucket = map.computeIfAbsent(id, ...); // Atomic Get/Create
    synchronized(bucket) {
        // Only one thread touches THIS bucket at a time
        // No AtomicLong needed (Long is faster)
    }
    ```

### Strategy C: Lock-Free (CAS) (Advanced)
use `AtomicReference` and `compareAndSet` loops.
*   **Pros**: Zero blocking (fastest theoretical performance).
*   **Cons**: **Extremely Complex**. See Section 4.

---

## 3. Distributed Strategy (Redis + Lua) ✅
When you have 100 servers, local locks don't work. We need a "Distributed Lock" or atomic database operation.

### The Lua Solution
Redis is single-threaded. A Lua script runs Atomically.
*   **Logic**: `HMGET` -> Math -> `HMSET`
*   **Code**:
    ```lua
    local tokens = redis.call('HGET', KEY)
    -- ... math ...
    redis.call('HSET', KEY, new_tokens)
    ```
*   **Benefit**: No network round-trips. No race conditions.

---

## 4. Deep Dive: Why is Lock-Free (CAS) so hard?

You asked: *"Why is this implementation difficult? Is it better?"*

**How it looks:**
Instead of `synchronized`, you do this:
```java
while (true) {
    Bucket oldBucket = ref.get();
    Bucket newBucket = calculateRefill(oldBucket); // Create COPY
    
    if (newBucket.tokens > 0) {
        newBucket.tokens--;
        // Try to swap OLD with NEW
        if (ref.compareAndSet(oldBucket, newBucket)) {
            return true; // Success!
        }
        // Failed? Someone else modified it. SPIN SEQUENCE (Retry loop)
    } else {
        return false;
    }
}
```

**Why it's difficult:**
1.  **The Retry Loop**: If contention is high (1000 threads hitting one user), they all calculate, fail CAS, retry, calculate, fail CAS... This burns CPU ("Live Lock").
2.  **Object Creation**: You have to clone the bucket every time (Immutable data structures).
3.  **ABA Problem**: If A changes to B, then back to A, the CAS thinks nothing changed (though this is solved by Java's Garbage Collection usually).

**Is it better?**
*   **For Low Contention**: Yes, it's faster (no sleep).
*   **For High Contention**: **NO**. `synchronized` is actually better because it puts threads to sleep instead of burning CPU.
*   **For Interview**: Stick to **Strategy B (Fine-Grained)** or **Strategy 3 (Redis)**. They are easier to write and debug.

---

## 5. The Virtual Threads Era (Java 21+)

You asked: *"What does the solution look like with Virtual Threads?"*

**The Code:**
It looks **IDENTICAL** to Strategy B (`synchronized`).
```java
// Logic DOES NOT CHANGE
public boolean allow(String clientId) {
    synchronized(bucket) {
        ...
    }
}
```

**The Execution:**
*   **Old Java (Platform Threads)**: If 10,000 threads block on `synchronized`, the OS crashes (too many threads).
*   **Java 21 (Virtual Threads)**: If 10,000 threads block, the JVM simply **unmounts** them. The underlying OS threads are free to do other work.

**Is it better than Strategy B?**
It **IS** Strategy B!
But now, Strategy B is *scalable*.
*   Before: To handle 1 million connections, you needed "Reactive" code (CompletableFuture / WebFlux).
*   Now: You can just use `synchronized` blocks. This is why Java developers are celebrating—simple code is now fast code.

