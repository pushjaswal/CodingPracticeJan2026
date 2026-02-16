package org.example.atlassian;

import java.util.*;
import java.util.stream.Collectors;

public class RankTeamsSystem {

    public String rankTeams(String[] votes) {

        Map<Character, int[]> map = new HashMap<>();

        int n = votes[0].length();
        for(char team: votes[0].toCharArray()) {
            map.put(team, new int[n]);
        }

        for(String vote: votes) {
            for(int i = 0; i < n; i++) {
                map.get(vote.charAt(i))[i]++;
            }
        }

        List<Character> list = new ArrayList<>(map.keySet());
        list.sort((a, b) -> {
            int[] votesA = map.get(a);
            int[] votesB = map.get(b);

            for (int i = 0; i < votesA.length; i++) {
                if (votesA[i] != votesB[i]) {
                    return votesB[i] - votesA[i];
                }
            }

            return a - b;
        });

        return list.stream().map(String::valueOf).collect(Collectors.joining());
    }
}
