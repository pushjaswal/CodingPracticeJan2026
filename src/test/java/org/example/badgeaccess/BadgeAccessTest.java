package org.example.badgeaccess;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.openai.coding.badgeaccess.BadgeAccess;
import org.junit.jupiter.api.Test;

class BadgeAccessTest {

    @Test
    void testBasicMismatch() {
        BadgeAccess current = new BadgeAccess();
        String[][] records = {
            {"Paul", "enter"},
            {"Paul", "exit"},
            {"Paul", "exit"}, // Error: Exit without Enter
            {"John", "enter"},
            {"John", "enter"}, // Error: Enter without Exit (previous session)
        };

        Map<String, List<String>> result = current.findMismatchedEntries(records);

        // "exit" list -> Missing Enter
        assertTrue(result.get("exit").contains("Paul"));

        // "enter" list -> Missing Exit
        assertTrue(result.get("enter").contains("John"));
    }

    @Test
    void testRemainingInBuilding() {
        BadgeAccess current = new BadgeAccess();
        String[][] records = {
            {"Paul", "enter"}, // End of day. Paul is still inside.
        };

        Map<String, List<String>> result = current.findMismatchedEntries(records);

        // Should be in "Missing Exit" list
        assertTrue(result.get("enter").contains("Paul"), "Paul entered but never exited, should optionally appear in 'enter' (Missing Exit) list");
    }
}
