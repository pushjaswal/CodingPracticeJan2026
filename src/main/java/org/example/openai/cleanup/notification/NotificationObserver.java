package org.example.openai.cleanup.notification;

/**
 * OBSERVER PATTERN
 * For cross-cutting concerns like logging and metrics.
 */
public interface NotificationObserver {

    void onNotificationSent(NotificationType type, String userId);
}
