package org.example.openai.cleanup;

public class RemindHandler implements CommandHandler {


    @Override
    public String execute(String args) {
        if (args == null || args.isBlank()) return "Usage: /remind <second> <message>";

        String[] parts = args.trim().split(" ", 2);

        if (parts.length < 2) return "Usage: /remind <second> <message>";

        try {
            int seconds = Integer.parseInt(parts[0]);
            String message = parts[1];

            return "Reminder set for " + seconds + "s: " + message;
        } catch (NumberFormatException e) {
            return "Error: Seconds must be a number!";
        }
    }
}
