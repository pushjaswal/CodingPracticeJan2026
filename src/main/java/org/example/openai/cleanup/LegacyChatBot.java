package org.example.openai.cleanup;

public class LegacyChatBot {

    // Global state? Bad idea.
    public static int msgCount = 0;

    public String receive(String message) {
        msgCount++;

        // 1. Parsing logic mixed with execution
        if (message.startsWith("@Meet")) {
            // Hardcoded "Business Logic"
            String[] parts = message.split(" ");
            if (parts.length < 2) {
                return "Error: Who is this for?";
            }
            String user = parts[1];
            // Tightly coupled "Integration"
            System.out.println("Calling Google API for " + user + "...");
            return "https://meet.google.com/abc-123-" + user;
        } else if (message.startsWith("/remind")) {
            // Complex parsing logic inside the 'if' block
            String[] parts = message.split(" ");
            int time = Integer.parseInt(parts[1]); // What if this fails? Exception!
            String text = "";
            for (int i = 2; i < parts.length; i++) {
                text += parts[i] + " "; // String concatenation in loop
            }
            // Side effect
            System.out.println("Setting timer for " + time + "s");
            return "Reminder set: " + text;
        } else if (message.contains("urgent")) {
            // Random rule embedded in matching logic
            return "!! URGENT MESSAGE RECEIVED !!";
        } else if (message.equals("!stats")) {
            return "Messages processed: " + msgCount;
        }

        return "Unknown command";
    }

    public static void main(String[] args) {
        LegacyChatBot bot = new LegacyChatBot();
        System.out.println(bot.receive("@Meet Alice"));
        System.out.println(bot.receive("/remind 60 Buy milk"));
    }
}
