package org.example.ratelimiter;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.openai.coding.ratelimiter.RateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private RateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        rateLimiter = new RateLimiter();
    }

    @Test
    void testBasicAllowance() {
        // Should allow 10 requests immediately
        for (int i = 0; i < 10; i++) {
            assertTrue(rateLimiter.allow("user1"), "Request " + i + " should be allowed");
        }
        // 11th should fail
        assertFalse(rateLimiter.allow("user1"), "Request 11 should be rejected");
    }

    @Test
    void testRefill() throws InterruptedException {
        // Consume all tokens
        for (int i = 0; i < 10; i++) {
            rateLimiter.allow("user2");
        }
        assertFalse(rateLimiter.allow("user2"));

        // Wait 1.1 seconds (should refill 10 tokens)
        Thread.sleep(1100);

        assertTrue(rateLimiter.allow("user2"), "Should allow after refill");
    }

    @Test
    void testConcurrency() throws InterruptedException {
        int threads = 10;
        AtomicInteger allowedCount;
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            allowedCount = new AtomicInteger(0);

            // 10 threads hitting "user3" simultaneously
            for (int i = 0; i < 20; i++) {
                executor.submit(() -> {
                    if (rateLimiter.allow("user3")) {
                        allowedCount.incrementAndGet();
                    }
                });
            }

            executor.shutdown();
            executor.awaitTermination(1, TimeUnit.SECONDS);
        }

        // Even with race conditions, we should NEVER allow more than 10
        assertEquals(10, allowedCount.get(), "Should strictly allow only capacity limit");
    }
}
