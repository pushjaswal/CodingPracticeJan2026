# Binary Search Patterns for Interviews 🔍

## The "Exact Match" (Standard)
*   **Goal**: Find if `target` exists.
*   **Loop**: `while (low <= high)`
*   **Action**:
    *   `match`: Return index.
    *   `too small`: `low = mid + 1`
    *   `too big`: `high = mid - 1`

---

## The "Floor" (LeetCode 981) 📉
*   **Goal**: Find the **largest** number `<=` target.
*   **Mnemonic**: **"Record & Move Right"**
*   **Logic**:
    *   We want the *latest* timestamp that is still valid.
    *   If `mid.time <= target`:
        *   ✅ **It's Valid!** It *could* be the answer.
        *   **Record it**: `ans = mid`
        *   **Move Right**: Try to find a *later* (bigger) valid one. `low = mid + 1`
    *   If `mid.time > target`:
        *   ❌ **Invalid!** It's in the future.
        *   **Move Left**: `high = mid - 1`

### Code Template
```java
// Template for "Largest value <= Target"
int low = 0, high = list.size() - 1;
String ans = "";

while (low <= high) {
    int mid = low + (high - low) / 2;
    if (list.get(mid) <= target) {
        ans = list.get(mid); // 1. Record Candidate
        low = mid + 1;       // 2. Try to find Better (Bigger)
    } else {
        high = mid - 1;      // 3. Too big, ignore
    }
}
return ans;
```

---

## The "Ceiling" (Inverse) 📈
*   **Goal**: Find the **smallest** number `>=` target.
*   **Mnemonic**: **"Record & Move Left"**
*   **Logic**:
    *   If `mid >= target`:
        *   ✅ Valid!
        *   **Record it**: `ans = mid`
        *   **Move Left**: Try to find a *smaller* valid one. `high = mid - 1`
    *   Else: `low = mid + 1`
