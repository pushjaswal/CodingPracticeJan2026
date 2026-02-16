package org.example.atlassian;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class RankTeamsSystemTest {

    private RankTeamsSystem rankTeamsSystem;

    @BeforeEach
    void init() {
        rankTeamsSystem = new RankTeamsSystem();
    }

    @Test
    void testSecondPositionTieBreaker() {
        String[] votes = {"ABC", "ACB", "ACB"};
        assertEquals("ACB", rankTeamsSystem.rankTeams(votes));
    }
}
