package org.example.openai.cleanup.practice;

/**
 * PRACTICE EXERCISE: Webhook Processor
 *
 * This is intentionally messy code. Your task:
 * 1. Identify all code smells and issues (aim for 10+)
 * 2. Propose refactoring using appropriate design patterns
 * 3. Implement a clean version
 *
 * Time yourself: 5 min to identify issues, 20 min to refactor
 */
public class LegacyWebhookProcessor {

    // Hmm, what's wrong here?
    public static boolean debugMode = false;
    public static int processedCount = 0;
    public static int errorCount = 0;

    public String processWebhook(String type, String payload) {
        processedCount++;

        if (debugMode) {
            System.out.println("DEBUG: Processing " + type + " with payload: " + payload);
        }

        // GitHub webhooks
        if (type.equals("github.push")) {
            String[] parts = payload.split("\\|");
            String repo = parts[0];
            String branch = parts[1];
            String author = parts[2];

            if (branch.equals("main") || branch.equals("master")) {
                System.out.println("ALERT: Push to protected branch!");
                // Send Slack notification
                System.out.println("Sending to Slack: Production push by " + author);
            }

            // Update database
            System.out.println("INSERT INTO commits (repo, branch, author) VALUES (...)");
            return "GitHub push processed for " + repo;

        } else if (type.equals("github.pr")) {
            String[] parts = payload.split("\\|");
            String repo = parts[0];
            String prNumber = parts[1];
            String action = parts[2]; // opened, closed, merged

            if (action.equals("opened")) {
                // Run CI
                System.out.println("Triggering CI pipeline...");
                return "CI triggered for PR #" + prNumber;
            } else if (action.equals("merged")) {
                // Deploy
                System.out.println("Starting deployment...");
                return "Deployment started for " + repo;
            }
            return "PR event processed";

        } else if (type.equals("stripe.payment")) {
            String[] parts = payload.split("\\|");
            String customerId = parts[0];
            String amount = parts[1];
            String currency = parts[2];

            double amt = Double.parseDouble(amount);
            if (amt > 10000) {
                System.out.println("FRAUD ALERT: Large payment detected!");
                // Block the payment
                return "Payment blocked for review";
            }

            // Process payment
            System.out.println("Processing payment of " + amount + " " + currency);
            // Send receipt email
            String email = getCustomerEmail(customerId);
            System.out.println("Sending receipt to " + email);
            return "Payment processed: " + amount + " " + currency;

        } else if (type.equals("stripe.refund")) {
            String[] parts = payload.split("\\|");
            String paymentId = parts[0];
            String reason = parts.length > 1 ? parts[1] : "No reason provided";

            System.out.println("Processing refund for " + paymentId + ": " + reason);
            return "Refund processed";

        } else if (type.equals("slack.message")) {
            String[] parts = payload.split("\\|");
            String channel = parts[0];
            String user = parts[1];
            String message = parts[2];

            // Log message for compliance
            System.out.println("COMPLIANCE LOG: [" + channel + "] " + user + ": " + message);

            // Check for keywords
            if (message.toLowerCase().contains("password") ||
                message.toLowerCase().contains("secret") ||
                message.toLowerCase().contains("api key")) {
                System.out.println("SECURITY ALERT: Sensitive data in message!");
                return "Warning: Sensitive data detected";
            }

            return "Message logged";

        } else if (type.equals("pagerduty.incident")) {
            String[] parts = payload.split("\\|");
            String severity = parts[0];
            String title = parts[1];
            String service = parts.length > 2 ? parts[2] : "unknown";

            if (severity.equals("critical")) {
                // Page on-call
                System.out.println("PAGING ON-CALL ENGINEER!");
                // Send SMS
                System.out.println("Sending SMS to on-call...");
                // Create Jira ticket
                System.out.println("Creating Jira ticket...");
            } else if (severity.equals("warning")) {
                // Just log
                System.out.println("Warning: " + title);
            }

            return "Incident processed: " + title;
        }

        errorCount++;
        return "Unknown webhook type: " + type;
    }

    private String getCustomerEmail(String customerId) {
        // Pretend database lookup
        return customerId + "@example.com";
    }

    public static void main(String[] args) {
        LegacyWebhookProcessor processor = new LegacyWebhookProcessor();

        // Test various webhooks
        System.out.println(processor.processWebhook("github.push", "myrepo|main|alice"));
        System.out.println(processor.processWebhook("stripe.payment", "cust_123|5000|USD"));
        System.out.println(processor.processWebhook("slack.message", "#general|bob|check the api key"));
        System.out.println(processor.processWebhook("pagerduty.incident", "critical|Database down|mysql"));
    }
}
