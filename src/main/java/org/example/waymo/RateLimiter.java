package org.example.waymo;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Difficulty: Medium | Relevance: Very common for backend interviews
 * You're building an API rate limiter. Implement a class that limits requests
 * to at most maxRequests within a sliding window of windowSizeSeconds.
 */

public class RateLimiter {

    private final int maxRequests;
    private final int windowSizeSeconds;
    private final Deque<Integer> timestamps;

    public RateLimiter(int maxRequests, int windowSizeSeconds) {
        this.maxRequests = maxRequests;
        this.windowSizeSeconds = windowSizeSeconds;
        this.timestamps =  new ArrayDeque<>();
    }

    public boolean allowRequest(int timestamp) {
        int windowStart = timestamp - windowSizeSeconds;
        while (!timestamps.isEmpty() && timestamps.peekFirst() <= windowStart) {
            timestamps.pollFirst();
        }

        if (timestamps.size() < maxRequests) {
            timestamps.offer(timestamp);
            return true;
        }

        return false;
    }

    public static void main(String[] args) {
        RateLimiter rateLimiter = new RateLimiter(3, 5);
        System.out.println(rateLimiter.allowRequest(1));
        System.out.println(rateLimiter.allowRequest(2));
        System.out.println(rateLimiter.allowRequest(3));
        System.out.println(rateLimiter.allowRequest(4));
        System.out.println(rateLimiter.allowRequest(6));
        System.out.println(rateLimiter.allowRequest(7));

    }

}
