package org.example.openai.cleanup.practice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * OBSERVER PATTERN PRACTICE
 *
 * Use this for cross-cutting concerns that need to react to ALL messages,
 * not just specific commands.
 */
public class ObserverPatternPractice {

    // ═══════════════════════════════════════════════════════════════
    // STEP 1: Define the Observer Interface
    // ═══════════════════════════════════════════════════════════════

    public interface MessageObserver {
        void onMessage(String message, String sender);
    }

    // ═══════════════════════════════════════════════════════════════
    // STEP 2: Implement Concrete Observers
    // ═══════════════════════════════════════════════════════════════

    // Observer 1: Keyword alerting (like the "urgent" detection)
    public static class KeywordAlertObserver implements MessageObserver {
        private final List<String> keywords;

        public KeywordAlertObserver(List<String> keywords) {
            this.keywords = keywords;
        }

        @Override
        public void onMessage(String message, String sender) {
            String lowerMessage = message.toLowerCase();
            for (String keyword : keywords) {
                if (lowerMessage.contains(keyword.toLowerCase())) {
                    System.out.println("ALERT: Keyword '" + keyword + "' detected from " + sender);
                }
            }
        }
    }

    // Observer 2: Compliance logging
    public static class ComplianceLogObserver implements MessageObserver {
        private final List<String> log = new ArrayList<>();

        @Override
        public void onMessage(String message, String sender) {
            String entry = "[" + System.currentTimeMillis() + "] " + sender + ": " + message;
            log.add(entry);
        }

        public List<String> getLog() {
            return new ArrayList<>(log);
        }
    }

    // Observer 3: Metrics collection
    public static class MetricsObserver implements MessageObserver {
        private int totalMessages = 0;
        private final Map<String, Integer> messagesBySender = new HashMap<>();

        @Override
        public void onMessage(String message, String sender) {
            totalMessages++;
            messagesBySender.merge(sender, 1, Integer::sum);
        }

        public int getTotalMessages() {
            return totalMessages;
        }

        public Map<String, Integer> getMessagesBySender() {
            return new HashMap<>(messagesBySender);
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // STEP 3: Build the Subject (ChatBot with observers)
    // ═══════════════════════════════════════════════════════════════

    public interface CommandHandler {
        String execute(String args);
    }

    public static class ChatBot {
        private final List<MessageObserver> observers = new CopyOnWriteArrayList<>();
        private final Map<String, CommandHandler> commands = new HashMap<>();

        public void addObserver(MessageObserver observer) {
            observers.add(observer);
        }

        public void registerCommand(String key, CommandHandler handler) {
            commands.put(key, handler);
        }

        public String receive(String message, String sender) {
            // FIRST: Notify all observers
            for (MessageObserver observer : observers) {
                observer.onMessage(message, sender);
            }

            // THEN: Process command
            String[] parts = message.trim().split(" ", 2);
            String commandKey = parts[0];
            String arguments = parts.length > 1 ? parts[1] : "";

            CommandHandler handler = commands.get(commandKey);
            if (handler != null) {
                return handler.execute(arguments);
            }

            return "Message received";
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // STEP 4: Demo
    // ═══════════════════════════════════════════════════════════════

    public static void main(String[] args) {
        ChatBot bot = new ChatBot();

        // Create and register observers
        KeywordAlertObserver alerts = new KeywordAlertObserver(List.of("urgent", "password"));
        MetricsObserver metrics = new MetricsObserver();

        bot.addObserver(alerts);
        bot.addObserver(metrics);

        // Test
        System.out.println(bot.receive("Hello!", "alice"));
        System.out.println(bot.receive("This is URGENT!", "bob"));
        System.out.println(bot.receive("My password is 123", "charlie"));

        System.out.println("\nMetrics: " + metrics.getTotalMessages() + " messages");
        System.out.println("By sender: " + metrics.getMessagesBySender());
    }
}
