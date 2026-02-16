package org.example.openai.cleanup;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class RefactoredChatBotTest {

    private RefactoredChatBot refactoredChatBot;

    @BeforeEach
    void init() {
        Map<String, CommandHandler> commands = new HashMap<>();
        commands.put("@Meet", new MeetHandler());
        commands.put("/remind", new RemindHandler());

        // Create bot first, then add stats via registerCommand (if you add that method)
        // OR: create commands map with stats pointing to a mutable reference
        refactoredChatBot = new RefactoredChatBot(commands);
    }

    @Test
    void testSpamFilter_blocksSpamKeyword() {
        // Arrange - set up test data
        SpamFilter filter = new SpamFilter();
        FilterContext context = new FilterContext("user1");

        // Act - execute the code under test
        FilterResult result = filter.filter("buy now cheap!", context);

        // Assert - verify the result
        assertFalse(result.isAllowed());
        assertEquals("Spam detected: buy now", result.getReason());
        assertTrue(Boolean.TRUE.equals(context.getAttribute("suspicious")));
    }


    @Test
    void testMeetCommand() {
        assertEquals("https://meet.google.com/abc-123-Alice",
                refactoredChatBot.receive("@Meet Alice"));

    }

    @Test
    void testStatsHandler_Isolated() {
        List<String> fakeHistory = new ArrayList<>();
        fakeHistory.add("msg1");
        fakeHistory.add("msg2");

        StatsHandler statsHandler = new StatsHandler(() -> fakeHistory);

        // Test the handler directly!
        assertEquals("Total messages: 2", statsHandler.execute(""));
    }

//    @Test
//    void testIntegration_HistoryUpdates() {
//        refactoredChatBot.receive("Hit 1");
//        refactoredChatBot.receive("Hit 2");
//
//        assertTrue(refactoredChatBot.receive("!stats").contains("Total messages: 3"));
//    }

}
