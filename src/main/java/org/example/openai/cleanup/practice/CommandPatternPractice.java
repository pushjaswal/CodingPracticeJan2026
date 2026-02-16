package org.example.openai.cleanup.practice;

import java.util.HashMap;
import java.util.Map;

/**
 * COMMAND PATTERN PRACTICE
 *
 * Follow along and implement each step.
 * This teaches you the pattern you'll use in interviews.
 */
public class CommandPatternPractice {

    // ═══════════════════════════════════════════════════════════════
    // STEP 1: Define the Command Interface
    // ═══════════════════════════════════════════════════════════════
    //
    // Key insight: Single method, takes arguments, returns result
    // Keep it simple - don't over-engineer

    public interface CommandHandler {
        String execute(String args);
    }

    // ═══════════════════════════════════════════════════════════════
    // STEP 2: Implement Concrete Commands
    // ═══════════════════════════════════════════════════════════════
    //
    // Each command:
    // - Has single responsibility
    // - Handles its own argument parsing
    // - Has proper error handling
    // - Is independently testable

    public static class MeetHandler implements CommandHandler {
        @Override
        public String execute(String args) {
            // Validate input
            if (args == null || args.isBlank()) {
                return "Usage: @Meet <participant>";
            }

            // Business logic (simplified)
            String participant = args.trim();
            return "https://meet.google.com/abc-123-" + participant;
        }
    }

    public static class RemindHandler implements CommandHandler {
        @Override
        public String execute(String args) {
            if (args == null || args.isBlank()) {
                return "Usage: /remind <seconds> <message>";
            }

            String[] parts = args.trim().split(" ", 2);
            if (parts.length < 2) {
                return "Usage: /remind <seconds> <message>";
            }

            try {
                int seconds = Integer.parseInt(parts[0]);
                String message = parts[1];

                // In real code: schedule the reminder
                return "Reminder set for " + seconds + "s: " + message;
            } catch (NumberFormatException e) {
                return "Error: First argument must be a number";
            }
        }
    }

    public static class HelpHandler implements CommandHandler {
        private final Map<String, CommandHandler> commands;

        public HelpHandler(Map<String, CommandHandler> commands) {
            this.commands = commands;
        }

        @Override
        public String execute(String args) {
            StringBuilder sb = new StringBuilder("Available commands:\n");
            for (String cmd : commands.keySet()) {
                sb.append("  ").append(cmd).append("\n");
            }
            return sb.toString();
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // STEP 3: Build the Invoker (Registry + Dispatcher)
    // ═══════════════════════════════════════════════════════════════
    //
    // The invoker:
    // - Maintains a registry of commands
    // - Parses the command key from input
    // - Dispatches to the appropriate handler
    // - Handles unknown commands gracefully

    public static class ChatBot {
        private final Map<String, CommandHandler> commands = new HashMap<>();

        public ChatBot() {
            // Register built-in commands
            commands.put("@Meet", new MeetHandler());
            commands.put("/remind", new RemindHandler());
            commands.put("/help", new HelpHandler(commands));
        }

        // Allow runtime registration (Open for extension!)
        public void registerCommand(String key, CommandHandler handler) {
            commands.put(key, handler);
        }

        public String receive(String message) {
            if (message == null || message.isBlank()) {
                return "Empty message";
            }

            // Parse: split into command and arguments
            String[] parts = message.trim().split(" ", 2);
            String commandKey = parts[0];
            String arguments = parts.length > 1 ? parts[1] : "";

            // Dispatch
            CommandHandler handler = commands.get(commandKey);
            if (handler != null) {
                return handler.execute(arguments);
            }

            return "Unknown command: " + commandKey + ". Type /help for available commands.";
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // STEP 4: Demonstrate Extensibility
    // ═══════════════════════════════════════════════════════════════
    //
    // INTERVIEW KEY POINT: Show how easy it is to add new commands
    // WITHOUT modifying existing code (Open/Closed principle)

    public static class WeatherHandler implements CommandHandler {
        @Override
        public String execute(String args) {
            if (args == null || args.isBlank()) {
                return "Usage: /weather <city>";
            }
            // Simulated weather lookup
            return "Weather in " + args + ": Sunny, 72°F";
        }
    }

    public static class CalendarHandler implements CommandHandler {
        @Override
        public String execute(String args) {
            if (args == null || args.isBlank()) {
                return "Usage: /calendar <date>";
            }
            return "Calendar for " + args + ": 3 meetings scheduled";
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // STEP 5: Test It
    // ═══════════════════════════════════════════════════════════════

    public static void main(String[] args) {
        ChatBot bot = new ChatBot();

        // Test built-in commands
        System.out.println("=== Built-in Commands ===");
        System.out.println(bot.receive("@Meet Alice"));
        System.out.println(bot.receive("/remind 60 Buy groceries"));
        System.out.println(bot.receive("/help"));

        // Test error handling
        System.out.println("\n=== Error Handling ===");
        System.out.println(bot.receive("@Meet"));           // Missing arg
        System.out.println(bot.receive("/remind bad"));     // Bad number
        System.out.println(bot.receive("/unknown"));        // Unknown command

        // Demonstrate extensibility - ADD NEW COMMANDS AT RUNTIME!
        System.out.println("\n=== Adding New Commands (No code changes!) ===");
        bot.registerCommand("/weather", new WeatherHandler());
        bot.registerCommand("/calendar", new CalendarHandler());

        System.out.println(bot.receive("/weather Seattle"));
        System.out.println(bot.receive("/calendar tomorrow"));
        System.out.println(bot.receive("/help"));  // Now shows new commands!
    }
}
