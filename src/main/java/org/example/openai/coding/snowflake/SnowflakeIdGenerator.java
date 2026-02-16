package org.example.openai.coding.snowflake;

public class SnowflakeIdGenerator {

    private final long SEQUENCE_BITS = 12;
    private final long MACHINE_BITS = 5;
    private final long DATACENTER_BITS = 5;

    private final long MAX_SEQUENCE = ~(-1L << SEQUENCE_BITS);
    private final long MAX_MACHINE_ID = ~(-1L << MACHINE_BITS);
    private final long MAX_DATACENTER_ID = ~(-1L << DATACENTER_BITS);

    private final long MACHINE_SHIFT = SEQUENCE_BITS;
    private final long DATACENTER_SHIFT = SEQUENCE_BITS + MACHINE_BITS;
    private final long TIMESTAMP_SHIFT = SEQUENCE_BITS + MACHINE_BITS + DATACENTER_BITS;

    private final long datacenterId;
    private final long machineId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;

    private final long EPOCH = 1767225600000L;

    public SnowflakeIdGenerator(long datacenterId, long machineId) {
        this.datacenterId = datacenterId;
        this.machineId = machineId;
    }

    public synchronized long nextId() {
        long currentTimestamp = System.currentTimeMillis();

        if(currentTimestamp < lastTimestamp) {
            throw new RuntimeException("Clock moved backwards. Refusing to generate ID.");
        }

        if(currentTimestamp == lastTimestamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            if(sequence == 0) {
                currentTimestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = currentTimestamp;

        return ((currentTimestamp - EPOCH) << TIMESTAMP_SHIFT)
                | (datacenterId << DATACENTER_SHIFT)
                | (machineId << MACHINE_SHIFT)
                | (sequence);
    }

    private long waitNextMillis(long lastTimestamp) {

        long timestamp = System.currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }
}
