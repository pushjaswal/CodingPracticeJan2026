package org.example.openai.cleanup;

public class FilterResult {

    private final boolean allowed;
    private final String reason;

    private FilterResult(boolean allowed, String reason) {
        this.allowed = allowed;
        this.reason = reason;
    }

    public static FilterResult allow() {
        return new FilterResult(true, null);
    }

    public static FilterResult block(String reason) {
        return new FilterResult(false, reason);
    }

    public boolean isAllowed() {
        return allowed;
    }

    public String getReason() {
        return reason;
    }
}
