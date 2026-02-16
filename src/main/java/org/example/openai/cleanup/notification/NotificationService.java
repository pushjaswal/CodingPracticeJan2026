package org.example.openai.cleanup.notification;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * REFACTORED NotificationService
 *
 * Patterns used:
 * - Strategy: NotificationChannel for different notification types
 * - Observer: NotificationObserver for logging/metrics
 * - Dependency Injection: Channels injected via constructor
 * - Fail-Fast: Objects.requireNonNull validation
 * - Enum: NotificationType instead of magic strings
 */
public class NotificationService {

    private final Map<NotificationType, NotificationChannel> channels = new EnumMap<>(NotificationType.class);
    private final List<NotificationObserver> observers = new CopyOnWriteArrayList<>();

    public NotificationService(List<NotificationChannel> channelList) {
        Objects.requireNonNull(channelList, "channelList cannot be null");
        for (NotificationChannel channel : channelList) {
            channels.put(channel.getType(), channel);
        }
    }

    public void addObserver(NotificationObserver observer) {
        observers.add(observer);
    }

    public void notify(NotificationType type, String userId, String message) {
        Objects.requireNonNull(type, "type cannot be null");
        Objects.requireNonNull(userId, "userId cannot be null");
        Objects.requireNonNull(message, "message cannot be null");

        NotificationChannel channel = channels.get(type);
        if (channel == null) {
            throw new IllegalArgumentException("No channel registered for: " + type);
        }

        channel.send(userId, message);

        for (NotificationObserver observer : observers) {
            observer.onNotificationSent(type, userId);
        }
    }

    public static void main(String[] args) {
        // Wire up channels (Strategy)
        List<NotificationChannel> channels = List.of(
                new EmailChannel(),
                new SmsChannel(),
                new PushChannel()
        );
        NotificationService service = new NotificationService(channels);

        // Wire up observers (Observer)
        service.addObserver(new LoggingObserver());
        service.addObserver(new MetricsObserver());

        // Send notifications
        System.out.println("=== Sending Notifications ===\n");
        service.notify(NotificationType.EMAIL, "user123", "Welcome!");
        System.out.println();
        service.notify(NotificationType.SMS, "user456", "Code: 123456");
        System.out.println();
        service.notify(NotificationType.PUSH, "user789", "New message!");
    }
}
