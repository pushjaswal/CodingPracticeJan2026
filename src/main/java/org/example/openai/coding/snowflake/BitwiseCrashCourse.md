# Crash Course: Bitwise Operations for System Design

To build a **Distributed ID Generator** (Snowflake), you need to pack multiple numbers (Timestamp, Machine ID, Sequence) into a single `long` (64 bits).

Think of a `long` as a train with 64 integer seats. We allocate specific cars for specific data.

## 1. The Layout (Snowflake)
We want to pack 3 numbers into one 64-bit ID:
```
[ SIGN (1 bit) ] [ TIMESTAMP (41 bits) ] [ MACHINE_ID (10 bits) ] [ SEQUENCE (12 bits) ]
```

## 2. The Operators

### A. Left Shift (`<<`) "Move to your seat"
Imagine you have the number `1` (binary `001`).
`1 << 5` means "Move 5 spots to the left".
Result: `100000` (which is 32 in decimal).

**Usage:** We use this to move the Timestamp to the "front" of the ID.
```java
long timestamp = 12345;
long movedTimestamp = timestamp << 22; // Move it past the Machine and Sequence bits
```

### B. Bitwise OR (`|`) "Combine"
This acts like "Addition" but for bits that don't overlap.
```
  110000 (Timestamp)
| 000010 (Machine ID)
--------
  110010 (Combined ID)
```

**Usage:** We use this to glue the parts together.
```java
long finalId = (timestamp << 22) | (machineId << 12) | sequence;
```

### C. Bitwise AND (`&`) "Extract / Mask"
This is used to force a number to fit in its seat.
If `sequence` goes to 4097 (too big for 12 bits), we "cut off" the overflow.
```java
long mask = 0xFFF; // 111111111111 (12 ones)
long cleanSequence = rawSequence & mask;
```

## 3. The Code You Will Write
Your job will be to implement this logic:

```java
public synchronized long nextId() {
    long currentTimestamp = time();
    
    // ... logic to handle sequence incrementing ...
    
    return (currentTimestamp << 22) 
         | (machineId << 12) 
         | sequence;
}
```
