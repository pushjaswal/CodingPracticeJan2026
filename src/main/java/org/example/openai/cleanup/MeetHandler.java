package org.example.openai.cleanup;

public class MeetHandler implements CommandHandler {

    @Override
    public String execute(String args) {
        if(args == null || args.isBlank()) return "Error: Who is this for?";
        return "https://meet.google.com/abc-123-" + args.trim();
    }
}
