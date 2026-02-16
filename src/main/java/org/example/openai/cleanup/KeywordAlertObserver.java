package org.example.openai.cleanup;

public class KeywordAlertObserver implements ChatObserver {

    @Override
    public void onMessage(String message) {
        if(message.toLowerCase().contains("urgent")) {
            System.out.println("ALERT: Urgent message received!");
        }
    }
}
