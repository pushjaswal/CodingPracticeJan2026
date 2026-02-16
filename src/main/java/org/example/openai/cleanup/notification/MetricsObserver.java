package org.example.openai.cleanup.notification;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class MetricsObserver implements NotificationObserver {

    private final Map<NotificationType, AtomicInteger> counts = new EnumMap<>(NotificationType.class);

    public MetricsObserver() {
        for (NotificationType type : NotificationType.values()) {
            counts.put(type, new AtomicInteger(0));
        }
    }

    @Override
    public void onNotificationSent(NotificationType type, String userId) {
        counts.get(type).incrementAndGet();
        System.out.println("[METRIC] " + type.name().toLowerCase() + "_count++");
    }

    public String getStats() {
        return counts.toString();
    }
}
