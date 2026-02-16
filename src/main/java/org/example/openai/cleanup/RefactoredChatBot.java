package org.example.openai.cleanup;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public class RefactoredChatBot {

    private final List<ChatObserver> observers = new CopyOnWriteArrayList<>();
    private final List<MessageFilter> filters = new CopyOnWriteArrayList<>();
    private final Map<String, CommandHandler> commands;
    private final List<String> history;


    public RefactoredChatBot(Map<String, CommandHandler> commands) {
        this.history = new CopyOnWriteArrayList<>();
        this.commands = new HashMap<>(commands);
    }

    public void addObserver(ChatObserver observer) {
        observers.add(observer);
    }

    public void addFilter(MessageFilter filter) {
        filters.add(filter);
    }

    public List<String> getHistory() {
        return history;  // Or Collections.unmodifiableList(history) for safety
    }

    public String receive(String message) {
        if(message == null || message.isBlank()) return "Empty message";
        history.add(message);

        FilterContext context = new FilterContext("userId");
        for(MessageFilter filter: filters) {
            FilterResult filterResult = filter.filter(message, context);
            if(!filterResult.isAllowed()) return filterResult.getReason();
        }


        for(ChatObserver observer : observers) {
            observer.onMessage(message);
        }

        String[] parts = message.trim().split(" ", 2);
        String commandKey = parts[0];
        String arguments = parts.length > 1 ? parts[1] : "";

        CommandHandler handler = commands.get(commandKey);

        if(handler != null) return handler.execute(arguments);

        return "Unknown command";
    }

    public static void main(String[] args) {

        Map<String, CommandHandler> commands = new HashMap<>();
        commands.put("@Meet", new MeetHandler());
        commands.put("/remind", new RemindHandler());
        RefactoredChatBot bot = new RefactoredChatBot(commands);
        commands.put("!stats", new StatsHandler(bot::getHistory));

        bot.addFilter(new SpamFilter());        // First - flags suspicious
        bot.addFilter(new RateLimitFilter(6, 1000));  // Second - uses the flag

        bot.addObserver(new KeywordAlertObserver());
        MetricObserver metricObserver = new MetricObserver();
        bot.addObserver(metricObserver);


        System.out.println(bot.receive("buy now get rich!"));
        for (int i = 1; i <= 5; i++) {
            System.out.println("Message " + i + ": " + bot.receive("@Meet User" + i));
        }

        System.out.println(bot.receive("help, this is urgent!"));
        System.out.println(bot.receive("@Meet Alice"));
        System.out.println(bot.receive("/remind 100 Buy Bread"));
        System.out.println(bot.receive("/remind badvalue"));
        System.out.println(bot.receive("!stats"));

        System.out.println("\n=== Metrics ===");
        System.out.println(metricObserver.getStats());
    }
}
