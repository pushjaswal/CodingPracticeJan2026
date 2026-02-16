package org.example.openai.cleanup.practice;

import java.util.*;

public class GPUCreditManager {

    static class CreditEntry {
        int amount;
        long purchaseTime;
        long expiresAt;

        CreditEntry(int amount, long purchaseTime, long expiresAt) {
            this.amount = amount;
            this.purchaseTime = purchaseTime;
            this.expiresAt = expiresAt;
        }
    }

    Map<String, TreeMap<Long, CreditEntry>> creditMap = new HashMap<>();

    /**
     * Add credits to user's account
     * @param userId - the user
     * @param amount - number of credits to add
     * @param timestamp - when the purchase was made (epoch ms)
     * @param expiresAt - when these credits expire (epoch ms)
     */
    void addCredits(String userId, int amount, long timestamp, long expiresAt) {
        creditMap.computeIfAbsent(userId, k -> new TreeMap<>())
                        .put(expiresAt, new CreditEntry(amount, timestamp, expiresAt));
    }

    /**
     * Use credits from user's account (uses oldest non-expired credits first)
     * @param userId - the user
     * @param amount - credits to consume
     * @param timestamp - when the usage occurred (epoch ms)
     * @return true if sufficient credits available, false otherwise
     */
    boolean useCredits(String userId, int amount, long timestamp) {
        TreeMap<Long, CreditEntry> credits = creditMap.get(userId);

        if (credits == null) return false;
        int remaining = amount;
        Iterator<Map.Entry<Long, CreditEntry>> it = credits.entrySet().iterator();

        while (it.hasNext() && remaining > 0) {
            CreditEntry entry = it.next().getValue();

            if (entry.expiresAt <= timestamp) {
                it.remove();
                continue;
            }

            if (entry.purchaseTime > timestamp) continue;

            int take = Math.min(remaining, entry.amount);
            entry.amount -= take;
            remaining -= take;

            if(entry.amount == 0) it.remove();
        }
        return remaining == 0;
    }

    /**
     * Get available (non-expired) balance at a given point in time
     * @param userId - the user
     * @param timestamp - the point in time to check
     * @return available credits at that timestamp
     */
    int getBalance(String userId, long timestamp) {
        TreeMap<Long, CreditEntry> credits = creditMap.get(userId);

        if (credits == null) return 0;

        int total = 0;
        for(CreditEntry entry: credits.values()) {
            if (entry.expiresAt > timestamp && entry.purchaseTime <= timestamp) {
                total += entry.amount;
            }
        }
        return total;
    }
}
