package org.example.atlassian;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class VotingSystemTest {

    private VotingSystem votingSystem;

    @BeforeEach
    void init() {
        votingSystem = new VotingSystem();
    }

    @Test
    void testSingleBallot() {
        votingSystem.castVote(List.of("A", "B", "C"));
        assertEquals("A", votingSystem.getWinner());
        assertEquals(3, votingSystem.getPoints("A"));
    }

    @Test
    void testBasicScoring() {
        votingSystem.castVote(List.of("A", "B", "C"));

        assertEquals(3, votingSystem.getPoints("A"));
        assertEquals(2, votingSystem.getPoints("B"));
        assertEquals(1, votingSystem.getPoints("C"));
    }

    @Test
    void testTieBreaker() {
        votingSystem.castVote(List.of("A", "B", "C"));
        votingSystem.castVote(List.of("B", "A", "C"));
        assertEquals("A", votingSystem.getWinner());
    }
}
