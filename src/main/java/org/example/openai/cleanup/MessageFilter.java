package org.example.openai.cleanup;

public interface MessageFilter {

    FilterResult filter(String message, FilterContext context);
}
