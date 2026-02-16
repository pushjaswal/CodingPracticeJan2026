package org.example.openai.cleanup.practice.monsterbattle;

import java.util.List;

public class BattleOutcome {
    String winningTeam;
    List<String> log;

    public String getWinningTeam() {
        return winningTeam;
    }

    public void setWinningTeam(String winningTeam) {
        this.winningTeam = winningTeam;
    }

    public List<String> getLog() {
        return log;
    }

    public void setLog(List<String> log) {
        this.log = log;
    }
}
