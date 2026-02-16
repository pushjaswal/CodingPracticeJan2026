package org.example.openai.cleanup;

import java.util.List;
import java.util.function.Supplier;

public class StatsHandler implements CommandHandler {

    private final Supplier<List<String>> historySupplier;

    public StatsHandler(Supplier<List<String>> historySupplier) {
        this.historySupplier = historySupplier;
    }

    @Override
    public String execute(String args) {
        List<String> history = historySupplier.get();  // Lazy fetch
        return "Total messages: " + history.size();
    }
}
