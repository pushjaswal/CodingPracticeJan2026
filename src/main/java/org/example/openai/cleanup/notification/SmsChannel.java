package org.example.openai.cleanup.notification;

public class SmsChannel implements NotificationChannel {

    private static final int SMS_MAX_LENGTH = 160;

    @Override
    public void send(String userId, String message) {
        String truncated = message.substring(0, Math.min(SMS_MAX_LENGTH, message.length()));
        System.out.println("Sending SMS to user " + userId);
        System.out.println("Message: " + truncated);
    }

    @Override
    public NotificationType getType() {
        return NotificationType.SMS;
    }
}
