package org.example.openai.cleanup.notification;

public class PushChannel implements NotificationChannel {

    @Override
    public void send(String userId, String message) {
        System.out.println("Sending push to user " + userId);
        System.out.println("Alert: " + message);
    }

    @Override
    public NotificationType getType() {
        return NotificationType.PUSH;
    }
}
