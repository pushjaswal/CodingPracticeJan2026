package org.example.openai.cleanup.practice;

import java.util.ArrayList;
import java.util.List;

/**
 * PRACTICE EXERCISE: Notification Service
 *
 * Another messy code example. Find all issues and refactor.
 *
 * Hints for patterns to consider:
 * - Strategy Pattern (for different notification channels)
 * - Template Method (for common notification flow)
 * - Builder (for notification construction)
 * - Factory (for channel selection)
 */
public class LegacyNotificationService {

    public static List<String> sentNotifications = new ArrayList<>();

    public void sendNotification(String channel, String userId, String message, String priority) {

        // Validate... kind of
        if (message == null) {
            System.out.println("Error: message is null");
            return;
        }

        if (channel.equals("email")) {
            // Get user email from database
            String email = getUserEmail(userId);
            if (email == null) {
                System.out.println("Error: no email for user " + userId);
                return;
            }

            // Format email
            String subject;
            String body;
            if (priority.equals("high")) {
                subject = "[URGENT] " + message.substring(0, Math.min(50, message.length()));
                body = "<html><body style='color:red'>" + message + "</body></html>";
            } else if (priority.equals("medium")) {
                subject = "[Important] " + message.substring(0, Math.min(50, message.length()));
                body = "<html><body>" + message + "</body></html>";
            } else {
                subject = message.substring(0, Math.min(50, message.length()));
                body = "<html><body>" + message + "</body></html>";
            }

            // Send via SMTP
            System.out.println("Connecting to SMTP server...");
            System.out.println("Sending email to: " + email);
            System.out.println("Subject: " + subject);
            System.out.println("Body: " + body);
            sentNotifications.add("EMAIL:" + email + ":" + subject);

        } else if (channel.equals("sms")) {
            // Get user phone from database
            String phone = getUserPhone(userId);
            if (phone == null) {
                System.out.println("Error: no phone for user " + userId);
                return;
            }

            // SMS has character limit
            String smsMessage = message;
            if (message.length() > 160) {
                smsMessage = message.substring(0, 157) + "...";
            }

            // Add priority prefix
            if (priority.equals("high")) {
                smsMessage = "URGENT: " + smsMessage;
            }

            // Send via Twilio
            System.out.println("Calling Twilio API...");
            System.out.println("Sending SMS to: " + phone);
            System.out.println("Message: " + smsMessage);
            sentNotifications.add("SMS:" + phone + ":" + smsMessage);

        } else if (channel.equals("push")) {
            // Get user device tokens
            List<String> tokens = getDeviceTokens(userId);
            if (tokens.isEmpty()) {
                System.out.println("Error: no devices for user " + userId);
                return;
            }

            // Format push notification
            String title = priority.equals("high") ? "URGENT" : "Notification";
            String pushBody = message.length() > 100 ? message.substring(0, 97) + "..." : message;

            // Send to each device
            for (String token : tokens) {
                System.out.println("Sending push to device: " + token);
                System.out.println("Title: " + title);
                System.out.println("Body: " + pushBody);
                sentNotifications.add("PUSH:" + token + ":" + title);
            }

        } else if (channel.equals("slack")) {
            String slackUserId = getSlackUserId(userId);
            if (slackUserId == null) {
                System.out.println("Error: no Slack account for user " + userId);
                return;
            }

            // Format Slack message
            String slackMessage;
            if (priority.equals("high")) {
                slackMessage = ":rotating_light: *URGENT* :rotating_light:\n" + message;
            } else {
                slackMessage = message;
            }

            System.out.println("Posting to Slack...");
            System.out.println("User: " + slackUserId);
            System.out.println("Message: " + slackMessage);
            sentNotifications.add("SLACK:" + slackUserId + ":" + message);

        } else if (channel.equals("all")) {
            // Send to all channels - copy paste nightmare!
            sendNotification("email", userId, message, priority);
            sendNotification("sms", userId, message, priority);
            sendNotification("push", userId, message, priority);
            sendNotification("slack", userId, message, priority);
        } else {
            System.out.println("Unknown channel: " + channel);
        }
    }

    // Batch send to multiple users - more problems here
    public void sendBulkNotification(String channel, List<String> userIds, String message, String priority) {
        for (String userId : userIds) {
            try {
                sendNotification(channel, userId, message, priority);
            } catch (Exception e) {
                System.out.println("Failed for user " + userId + ": " + e.getMessage());
                // Continue to next user... but should we?
            }
        }
    }

    // Pretend database methods
    private String getUserEmail(String userId) {
        return userId + "@example.com";
    }

    private String getUserPhone(String userId) {
        return "+1555" + userId.hashCode() % 10000000;
    }

    private List<String> getDeviceTokens(String userId) {
        return List.of("device_" + userId + "_ios", "device_" + userId + "_android");
    }

    private String getSlackUserId(String userId) {
        return "U" + userId.toUpperCase();
    }

    public static void main(String[] args) {
        LegacyNotificationService service = new LegacyNotificationService();

        service.sendNotification("email", "user123", "Your order has shipped!", "medium");
        service.sendNotification("sms", "user456", "Your verification code is 123456", "high");
        service.sendNotification("push", "user789", "New message from Alice", "low");
        service.sendNotification("all", "user999", "System maintenance in 1 hour", "high");

        System.out.println("\nAll sent notifications:");
        for (String notification : sentNotifications) {
            System.out.println("  " + notification);
        }
    }
}
