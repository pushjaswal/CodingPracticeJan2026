package org.example.openai.cleanup.practice;

import java.util.*;

/**
 * GPU Credit System with Out-of-Order Events
 *
 * Key insight: Use Event Sourcing - store events, replay on query.
 * This handles out-of-order events naturally because we sort during replay.
 *
 * Interview approach: List + Sort (simple, correct, easy to explain)
 * - O(1) insert for addCredit/useCredit
 * - O(n log n) for getBalance (sort + replay)
 */
public class GPUCreditSystemOOO {

    record Credit(String id, int amount, int start, int end) {}
    record Usage(int timestamp, int amount) {}

    private List<Credit> credits = new ArrayList<>();
    private List<Usage> usages = new ArrayList<>();

    /**
     * Add a credit that's valid from [timestamp, timestamp + expiration]
     */
    public void addCredit(String id, int amount, int timestamp, int expiration) {
        credits.add(new Credit(id, amount, timestamp, timestamp + expiration));
    }

    /**
     * Record a usage event - we DON'T deduct here (event sourcing)
     * Validation happens during getBalance replay
     */
    public void useCredit(int timestamp, int amount) {
        usages.add(new Usage(timestamp, amount));
    }

    /**
     * Calculate balance at queryTime by replaying all events in order.
     *
     * Algorithm:
     * 1. Initialize remaining amounts for each credit
     * 2. Process usages in timestamp order
     * 3. For each usage, deduct from credits that were ACTIVE at that time
     * 4. Prioritize soonest-expiring credits (greedy)
     * 5. Sum remaining amounts of credits still valid at queryTime
     */
    public int getBalance(int queryTime) {
        // Track remaining amount for each credit
        Map<String, Integer> remaining = new HashMap<>();
        for (Credit c : credits) {
            remaining.put(c.id, c.amount);
        }

        // Process usages in timestamp order
        List<Usage> sortedUsages = new ArrayList<>(usages);
        sortedUsages.sort(Comparator.comparingInt(u -> u.timestamp));

        for (Usage usage : sortedUsages) {
            // Only process usages up to queryTime
            if (usage.timestamp > queryTime) break;

            int toUse = usage.amount;

            // Find credits ACTIVE at this usage timestamp, sorted by expiration
            List<Credit> eligible = credits.stream()
                .filter(c -> c.start <= usage.timestamp && usage.timestamp <= c.end)
                .filter(c -> remaining.get(c.id) > 0)
                .sorted(Comparator.comparingInt(c -> c.end))  // Soonest expiring first
                .toList();

            for (Credit c : eligible) {
                if (toUse == 0) break;
                int deduct = Math.min(remaining.get(c.id), toUse);
                remaining.merge(c.id, -deduct, Integer::sum);
                toUse -= deduct;
            }

            // If toUse > 0, usage couldn't be fully satisfied (insufficient credits)
        }

        // Sum credits still valid at queryTime
        return credits.stream()
            .filter(c -> c.start <= queryTime && queryTime <= c.end)
            .mapToInt(c -> remaining.get(c.id))
            .sum();
    }

    public static void main(String[] args) {
        System.out.println("=== GPU Credit System (Out-of-Order Events) ===\n");

        // Test 1: Basic in-order events
        System.out.println("--- Test 1: Basic Usage ---");
        GPUCreditSystemOOO sys1 = new GPUCreditSystemOOO();
        sys1.addCredit("c1", 100, 0, 10);  // Valid [0, 10]
        sys1.useCredit(5, 30);
        System.out.println("Balance at T=5: " + sys1.getBalance(5));  // 70
        System.out.println("Balance at T=15: " + sys1.getBalance(15)); // 0 (expired)

        // Test 2: Out-of-order events
        System.out.println("\n--- Test 2: Out-of-Order Events ---");
        GPUCreditSystemOOO sys2 = new GPUCreditSystemOOO();

        // Events arrive out of order!
        sys2.useCredit(5, 30);              // Usage at T=5 arrives first
        sys2.addCredit("c1", 100, 0, 10);   // Credit added later (but valid from T=0)

        System.out.println("Balance at T=5: " + sys2.getBalance(5));  // 70 (correctly applied)

        // Test 3: Multiple credits with expiration priority
        System.out.println("\n--- Test 3: Expiration Priority ---");
        GPUCreditSystemOOO sys3 = new GPUCreditSystemOOO();
        sys3.addCredit("c1", 50, 0, 5);   // Expires at T=5
        sys3.addCredit("c2", 50, 0, 10);  // Expires at T=10
        sys3.useCredit(3, 40);             // Should use c1 first (soonest expiring)

        System.out.println("Balance at T=3: " + sys3.getBalance(3));  // 60 (10 from c1 + 50 from c2)
        System.out.println("Balance at T=7: " + sys3.getBalance(7));  // 50 (c1 expired, c2 remains)

        // Test 4: Credit not yet valid
        System.out.println("\n--- Test 4: Credit Validity Window ---");
        GPUCreditSystemOOO sys4 = new GPUCreditSystemOOO();
        sys4.addCredit("c1", 100, 10, 10);  // Valid [10, 20]
        sys4.useCredit(5, 50);               // Usage at T=5 (credit not yet valid!)

        System.out.println("Balance at T=5: " + sys4.getBalance(5));   // 0 (credit not valid yet)
        System.out.println("Balance at T=15: " + sys4.getBalance(15)); // 100 (credit valid, usage failed)

        // Test 5: Multiple out-of-order usages
        System.out.println("\n--- Test 5: Multiple Out-of-Order Usages ---");
        GPUCreditSystemOOO sys5 = new GPUCreditSystemOOO();
        sys5.addCredit("c1", 100, 0, 20);

        // Usages arrive in wrong order
        sys5.useCredit(15, 20);  // Later usage arrives first
        sys5.useCredit(5, 30);   // Earlier usage arrives second
        sys5.useCredit(10, 25);  // Middle usage arrives last

        // Replay processes in order: T=5 (30), T=10 (25), T=15 (20) = 75 total used
        System.out.println("Balance at T=20: " + sys5.getBalance(20)); // 25
    }
}
