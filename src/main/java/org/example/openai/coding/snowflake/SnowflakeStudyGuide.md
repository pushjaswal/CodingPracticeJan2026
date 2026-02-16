# Snowflake ID Generator Study Guide

## 1. The Challenge
Generate unique IDs across 1000 servers without talking to a central database.

## 2. The Solution: "Bit Packing"
We pack 3 pieces of information into one 64-bit `long`.

### A. The Layout (Memory Aid: "Time First")
Think of it like sorting files. You want them sorted by **Time** first, then by **Server**, then by **Count**.
```
[ SIGN (1) ] [ TIMESTAMP (41) ] [ MACHINE+DC (10) ] [ SEQUENCE (12) ]
```
*   **Timestamp (41 bits)**: Gives us ~69 years.
*   **Machine ID (10 bits)**: Allows 1024 servers ($2^{10}$).
*   **Sequence (12 bits)**: Allows 4096 IDs per millisecond ($2^{12}$).

### B. The Arithmetic Operations
1.  **Left Shift (`<<`)**: "Make Room". pushing `timestamp << 22` clears the empty space on the right for the other parts.
2.  **Bitwise OR (`|`)**: "Paste". It combines the non-overlapping numbers.
3.  **Bitwise AND (`&`)**: "Crop". Used for the sequence `(seq + 1) & MASK` to ensure it rolls over to 0 instead of crashing.

### C. The Visual Formula
```java
return (timestamp << 22)  // Move Time to the front
     | (machine   << 12)  // Move Machine to the middle
     | sequence;          // Sequence stays at the end
```

## 3. The Core Logic Flow (Interview Cheat Sheet)

**Step 1: Get Time**
`now = System.currentTimeMillis()`

**Step 2: Check Clock Skew (Danger Zone)**
`if (now < lastTimestamp) throw Error`
*   *Why?* If the clock moves backwards, you might generate duplicate IDs.

**Step 3: Handle Sequence**
`if (now == lastTimestamp)`:
    *   Increment Sequence.
    *   If Sequence overflows (hits 4096), **Wait for next millisecond**.
`else`:
    *   Reset Sequence to 0.

**Step 4: Update State**
`lastTimestamp = now`

**Step 5: Pack and Return**
`(now << 22) | (machine << 12) | sequence`

## 4. Why is this specific order used?
*   **Sortability**: Because Timestamp is at the **Most Significant Bits** (left-most), IDs are naturally sortable. Higher timestamp = Higher ID.
*   **Performance**: Bitwise ops are CPU native (1 cycle).

## 5. FAQs
*   **Q: Why 41 bits for time?**
    *   $2^{41}$ milliseconds ≈ 69 years.
*   **Q: What if I need more than 4096 IOPS per server?**
    *   Increase Sequence bits (borrow from machine bits), or get faster servers.
*   **Q: What if NTP moves the clock back?**
    *   Solution: Pause and wait, or use the "Logical Clock" concept (store sequence even across new timestamps).
