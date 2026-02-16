package org.example.atlassian;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VotingSystem {

    private Map<String, Integer> scores;
    private String currWinner = "";
    private int maxScore = 0;

    VotingSystem() {
        scores = new HashMap<>();
    }

    public void castVote(List<String> ballot) {
        int score = ballot.size();
        for(String candidate: ballot) {
            int newTotalScore = scores.merge(candidate, score, Integer::sum);
            score--;
            if (currWinner.isEmpty()) currWinner = candidate;
            else if(newTotalScore > scores.get(currWinner)) {
                currWinner = candidate;
                maxScore = newTotalScore;
            } else if(newTotalScore == maxScore) {
                if(candidate.compareTo(currWinner) < 0) currWinner = candidate;
            }
        }
    }

    public String getWinner() {
        return currWinner;
    }

    public int getPoints(String candidate) {
        return scores.get(candidate);
    }
}
