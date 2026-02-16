package org.example.openai.cleanup.notification;

public class LoggingObserver implements NotificationObserver {

    @Override
    public void onNotificationSent(NotificationType type, String userId) {
        System.out.println("[LOG] " + type + " sent to " + userId + " at " + System.currentTimeMillis());
    }
}
