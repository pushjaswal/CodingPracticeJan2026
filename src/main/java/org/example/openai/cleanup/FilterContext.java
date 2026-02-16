package org.example.openai.cleanup;

import java.util.HashMap;
import java.util.Map;

public class FilterContext {

    private final String userId;
    private final Map<String, Object> attributes = new HashMap<>();

    public FilterContext(String userId) {
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }

    public void setAttribute(String key, Object value) {
        attributes.put(key, value);
    }

    @SuppressWarnings("Unchecked")
    public <T> T getAttribute(String key) {
        return (T) attributes.get(key);
    }

    public boolean hasAttribute(String key) {
        return attributes.containsKey(key);
    }
}
