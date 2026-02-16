package org.example.openai.cleanup;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class MetricObserver implements ChatObserver {

    private final AtomicInteger totalMessages = new AtomicInteger(0);
    private final Map<String, AtomicInteger> commandCountMap = new ConcurrentHashMap<>();

    @Override
    public void onMessage(String message) {
        totalMessages.incrementAndGet();
        String command = message.split(" ")[0];
        commandCountMap.computeIfAbsent(command, k -> new AtomicInteger(0)).incrementAndGet();
    }

    public String getStats() {
        return "Total: " + totalMessages.get() + ", Commands: " + commandCountMap;
    }
}
