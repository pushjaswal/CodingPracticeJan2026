package org.example.openai.coding.ratelimiter;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class RateLimiter {

    static class Bucket {
        long capacity;
        long nanosPerToken;
        long availableTokens;
        long lastRefillNanos;

        Bucket(long capacity, long tokensPerSecond) {
            this.lastRefillNanos = System.nanoTime();
            this.capacity = capacity;
            this.nanosPerToken = 1_000_000_000L / tokensPerSecond;
            this.availableTokens = capacity;
        }
    }

    private final Map<String, Bucket> map = new ConcurrentHashMap<>();
    private final long DEFAULT_CAPACITY = 10;
    private final long DEFAULT_TOKENS_PER_SECOND = 10;

    public boolean allow(String clientId) {
        map.computeIfAbsent(clientId, k -> new Bucket(DEFAULT_CAPACITY, DEFAULT_TOKENS_PER_SECOND));
        Bucket bucket = map.get(clientId);
        synchronized (bucket) {
            refill(bucket);
            if(bucket.availableTokens > 0) {
                bucket.availableTokens--;
                return true;
            }
        }
        return false;
    }

    private void refill(Bucket bucket) {
        long now = System.nanoTime();
        long elapsed = now - bucket.lastRefillNanos;

        long tokensToAdd = elapsed / bucket.nanosPerToken;

        if(tokensToAdd > 0) {
            bucket.availableTokens = Math.min(bucket.capacity, bucket.availableTokens + tokensToAdd);
            bucket.lastRefillNanos += tokensToAdd * bucket.nanosPerToken;
        }
    }
}
