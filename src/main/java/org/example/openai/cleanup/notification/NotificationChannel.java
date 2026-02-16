package org.example.openai.cleanup.notification;

/**
 * STRATEGY PATTERN
 * Each notification channel implements this interface.
 * Eliminates the if/else chain on notification type.
 */
public interface NotificationChannel {

    void send(String userId, String message);

    NotificationType getType();
}
