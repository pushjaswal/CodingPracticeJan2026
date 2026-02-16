package org.example.openai.cleanup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SpamFilterTest {

    @Test
    void blocksMessageWithSpamKeyword() {
        SpamFilter filter = new SpamFilter();
        FilterContext context = new FilterContext("user1");

        FilterResult result = filter.filter("buy now and save!", context);

        assertFalse(result.isAllowed());
        assertTrue(result.getReason().contains("buy now"));
    }

    @Test
    void allowsCleanMessage() {
        // Arrange
        SpamFilter filter = new SpamFilter();
        FilterContext context = new FilterContext("user1");

        // Act
        FilterResult result = filter.filter("Hello world", context);

        // Assert
        assertTrue(result.isAllowed());
    }

    @Test
    void flagsSuspiciousButAllowsUrgentMessage() {
        // Arrange
        SpamFilter filter = new SpamFilter();
        FilterContext context = new FilterContext("user1");

        // Act
        FilterResult result = filter.filter("help this is urgent", context);

        // Assert
        assertTrue(result.isAllowed());  // Allowed...
        assertTrue(Boolean.TRUE.equals(context.getAttribute("suspicious")));  // ...but flagged!
    }
}
