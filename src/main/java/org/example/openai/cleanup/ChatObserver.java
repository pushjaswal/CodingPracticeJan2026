package org.example.openai.cleanup;

public interface ChatObserver {

    void onMessage(String message);
}
