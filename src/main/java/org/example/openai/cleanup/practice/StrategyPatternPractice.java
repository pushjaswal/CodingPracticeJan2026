package org.example.openai.cleanup.practice;

import java.util.HashMap;
import java.util.Map;

/**
 * STRATEGY PATTERN PRACTICE
 *
 * Use when you have the SAME operation but DIFFERENT algorithms/implementations.
 * Classic example: Notification channels (email, SMS, push, Slack)
 */
public class StrategyPatternPractice {

    // ═══════════════════════════════════════════════════════════════
    // STEP 1: Define the Strategy Interface
    // ═══════════════════════════════════════════════════════════════

    public interface NotificationStrategy {
        /**
         * Send a notification to a user.
         * @param userId The user to notify
         * @param message The message content
         * @param priority high, medium, low
         * @return Result of sending
         */
        NotificationResult send(String userId, String message, String priority);
    }

    // Simple result class
    public record NotificationResult(boolean success, String details) {}

    // ═══════════════════════════════════════════════════════════════
    // STEP 2: Implement Concrete Strategies
    // ═══════════════════════════════════════════════════════════════

    public static class EmailStrategy implements NotificationStrategy {
        @Override
        public NotificationResult send(String userId, String message, String priority) {
            // Get email address (injected service in real code)
            String email = userId + "@example.com";

            // Format based on priority
            String subject = switch (priority) {
                case "high" -> "[URGENT] " + truncate(message, 50);
                case "medium" -> "[Important] " + truncate(message, 50);
                default -> truncate(message, 50);
            };

            // Simulate sending
            System.out.println("EMAIL to " + email + ": " + subject);
            return new NotificationResult(true, "Sent to " + email);
        }
    }

    public static class SmsStrategy implements NotificationStrategy {
        private static final int SMS_LIMIT = 160;

        @Override
        public NotificationResult send(String userId, String message, String priority) {
            String phone = "+1555" + userId.hashCode() % 10000000;

            // SMS has character limit
            String smsMessage = message;
            if (priority.equals("high")) {
                smsMessage = "URGENT: " + message;
            }
            if (smsMessage.length() > SMS_LIMIT) {
                smsMessage = smsMessage.substring(0, SMS_LIMIT - 3) + "...";
            }

            System.out.println("SMS to " + phone + ": " + smsMessage);
            return new NotificationResult(true, "Sent to " + phone);
        }
    }

    public static class SlackStrategy implements NotificationStrategy {
        @Override
        public NotificationResult send(String userId, String message, String priority) {
            String slackId = "U" + userId.toUpperCase();

            String formatted = switch (priority) {
                case "high" -> ":rotating_light: *URGENT* :rotating_light:\n" + message;
                case "medium" -> ":warning: " + message;
                default -> message;
            };

            System.out.println("SLACK to " + slackId + ": " + formatted);
            return new NotificationResult(true, "Posted to " + slackId);
        }
    }

    public static class PushStrategy implements NotificationStrategy {
        @Override
        public NotificationResult send(String userId, String message, String priority) {
            String title = priority.equals("high") ? "URGENT" : "Notification";
            String body = truncate(message, 100);

            System.out.println("PUSH [" + title + "]: " + body);
            return new NotificationResult(true, "Push sent");
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // STEP 3: Build the Context (uses strategies)
    // ═══════════════════════════════════════════════════════════════

    public static class NotificationService {
        private final Map<String, NotificationStrategy> strategies = new HashMap<>();

        public NotificationService() {
            // Register default strategies
            strategies.put("email", new EmailStrategy());
            strategies.put("sms", new SmsStrategy());
            strategies.put("slack", new SlackStrategy());
            strategies.put("push", new PushStrategy());
        }

        // Allow adding custom strategies
        public void registerStrategy(String channel, NotificationStrategy strategy) {
            strategies.put(channel, strategy);
        }

        public NotificationResult notify(String channel, String userId, String message, String priority) {
            NotificationStrategy strategy = strategies.get(channel);
            if (strategy == null) {
                return new NotificationResult(false, "Unknown channel: " + channel);
            }
            return strategy.send(userId, message, priority);
        }

        // Notify on multiple channels
        public Map<String, NotificationResult> notifyAll(String userId, String message, String priority) {
            Map<String, NotificationResult> results = new HashMap<>();
            for (Map.Entry<String, NotificationStrategy> entry : strategies.entrySet()) {
                results.put(entry.getKey(), entry.getValue().send(userId, message, priority));
            }
            return results;
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // STEP 4: Demonstrate Extensibility
    // ═══════════════════════════════════════════════════════════════

    // Custom strategy - Discord notifications
    public static class DiscordStrategy implements NotificationStrategy {
        @Override
        public NotificationResult send(String userId, String message, String priority) {
            System.out.println("DISCORD webhook: " + message);
            return new NotificationResult(true, "Discord message sent");
        }
    }

    // Helper
    private static String truncate(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 3) + "...";
    }

    // ═══════════════════════════════════════════════════════════════
    // STEP 5: Demo
    // ═══════════════════════════════════════════════════════════════

    public static void main(String[] args) {
        NotificationService service = new NotificationService();

        System.out.println("=== Single Channel Notifications ===");
        service.notify("email", "alice", "Your order has shipped!", "medium");
        service.notify("sms", "bob", "Your verification code is 123456", "high");
        service.notify("slack", "charlie", "New comment on your PR", "low");

        System.out.println("\n=== Add Custom Channel (No code changes!) ===");
        service.registerStrategy("discord", new DiscordStrategy());
        service.notify("discord", "dave", "Server alert!", "high");

        System.out.println("\n=== Notify All Channels ===");
        Map<String, NotificationResult> results = service.notifyAll(
            "admin", "System maintenance in 1 hour", "high"
        );
        System.out.println("Results: " + results);
    }
}
