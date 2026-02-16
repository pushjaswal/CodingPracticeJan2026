package org.example.ratelimiter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.openai.coding.ratelimiter.DistributedRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DistributedRateLimiterTest {

    private DistributedRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        rateLimiter = new DistributedRateLimiter();
    }

    @Test
    void testDistributedAllowance() {
        // Should allow 10 requests (Capacity is 10 in the class)
        for (int i = 0; i < 10; i++) {
            assertTrue(rateLimiter.allow("dist_user_1"), "Request " + i + " should be allowed");
        }
        // 11th should fail
        assertFalse(rateLimiter.allow("dist_user_1"), "Request 11 should be rejected by Redis");
    }
}
