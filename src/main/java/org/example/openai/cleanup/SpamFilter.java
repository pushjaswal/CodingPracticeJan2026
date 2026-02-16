package org.example.openai.cleanup;

import java.util.Set;

import static org.example.openai.cleanup.FilterResult.allow;
import static org.example.openai.cleanup.FilterResult.block;

public class SpamFilter implements MessageFilter {

    private final Set<String> spamKeywords = Set.of("buy now", "free money", "click here");

    @Override
    public FilterResult filter(String message, FilterContext context) {
        String lower = message.toLowerCase();
        for(String keyword: spamKeywords) {
            if(lower.contains(keyword)) {
                context.setAttribute("suspicious", true);
                return block("Spam detected: " + keyword);
            }
        }

        if (lower.contains("urgent") || lower.contains("free")) {
            context.setAttribute("suspicious", true);
        }
        return allow();
    }
}
