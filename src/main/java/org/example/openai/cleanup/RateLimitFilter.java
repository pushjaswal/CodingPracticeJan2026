package org.example.openai.cleanup;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.example.openai.cleanup.FilterResult.allow;
import static org.example.openai.cleanup.FilterResult.block;

public class RateLimitFilter implements MessageFilter {

    private final int maxMessages;
    private final long windowMs;
    private final Map<String, List<Long>> userTimestamps = new ConcurrentHashMap<>();

    public RateLimitFilter(int maxMessages, long windowMs) {
        this.maxMessages = maxMessages;
        this.windowMs = windowMs;
    }

    @Override
    public FilterResult filter(String message, FilterContext context) {
        String userId = context.getUserId();
        int limit = Boolean.TRUE.equals(context.getAttribute("suspicious")) ? maxMessages / 2 : maxMessages;
        long now = System.currentTimeMillis();
        long currWindowMs = now - windowMs;

        List<Long> timestamps = userTimestamps.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>());
        timestamps.removeIf(timeStamp -> timeStamp <= currWindowMs);
        if(timestamps.size() >= limit) return block("Rate Limit Exceeded");
        timestamps.add(now);
        return allow();
    }
}
