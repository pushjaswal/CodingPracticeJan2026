package org.example.openai.cleanup.notification;

public class EmailChannel implements NotificationChannel {

    @Override
    public void send(String userId, String message) {
        System.out.println("Sending email to user " + userId);
        System.out.println("Subject: Notification");
        System.out.println("Body: " + message);
    }

    @Override
    public NotificationType getType() {
        return NotificationType.EMAIL;
    }
}
