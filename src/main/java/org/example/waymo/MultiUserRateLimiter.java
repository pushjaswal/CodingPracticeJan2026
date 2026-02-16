package org.example.waymo;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public class MultiUserRateLimiter {

    private final int maxRequests;
    private final int windowSizeSeconds;
    private final Map<String, Deque<Integer>> map = new HashMap<>();

    public MultiUserRateLimiter(int maxRequests, int windowSizeSeconds) {
        this.maxRequests = maxRequests;
        this.windowSizeSeconds = windowSizeSeconds;
    }

    public boolean allowRequest(String userId, int timestamp) {
        Deque<Integer> userTimestamps = map.computeIfAbsent(userId, k -> new ArrayDeque<>());

        int windowStart = timestamp - windowSizeSeconds;
        while (!userTimestamps.isEmpty() && userTimestamps.peekFirst() <= windowStart) {
            userTimestamps.pollFirst();
        }

        if(userTimestamps.size() < maxRequests) {
            userTimestamps.offer(timestamp);
            return true;
        }
        return false;
    }

    public static void main(String[] args) {
        MultiUserRateLimiter multiUserRateLimiter = new MultiUserRateLimiter(2, 5);

        System.out.println(multiUserRateLimiter.allowRequest("alice", 1));
        System.out.println(multiUserRateLimiter.allowRequest("bob", 1));
        System.out.println(multiUserRateLimiter.allowRequest("alice", 2));
        System.out.println(multiUserRateLimiter.allowRequest("alice", 3));
        System.out.println(multiUserRateLimiter.allowRequest("bob", 2));
    }
}
