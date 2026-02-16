package org.example.waymo.previoslyasked;

import java.util.Arrays;

public class MatchPlayerWithTrainers {

    public int matchPlayersAndTrainers(int[] players, int[] trainers) {
        Arrays.sort(players);
        Arrays.sort(trainers);
        int pIndex = 0;
        int tIndex = 0;
        int matches = 0;
        while (pIndex < players.length && tIndex < trainers.length) {
            if(players[pIndex] <= trainers[tIndex]) {
                matches++;
                pIndex++;
                tIndex++;
            } else tIndex++;
        }
        return matches;
    }

    public static void main(String[] args) {
        MatchPlayerWithTrainers solution = new MatchPlayerWithTrainers();

        // Test 1
        int[] players1 = {4, 7, 9};
        int[] trainers1 = {8, 2, 5, 8};
        System.out.println("Test 1: " + solution.matchPlayersAndTrainers(players1, trainers1));
        // Expected: 2

        // Test 2
        int[] players2 = {1, 1, 1};
        int[] trainers2 = {10};
        System.out.println("Test 2: " + solution.matchPlayersAndTrainers(players2, trainers2));
        // Expected: 1

        // Test 3
        int[] players3 = {3, 4};
        int[] trainers3 = {1, 1, 1};
        System.out.println("Test 3: " + solution.matchPlayersAndTrainers(players3, trainers3));
        // Expected: 0

        // Test 4
        int[] players4 = {1, 2, 3, 4, 5};
        int[] trainers4 = {1, 2, 3, 4, 5, 6, 7, 8};
        System.out.println("Test 4: " + solution.matchPlayersAndTrainers(players4, trainers4));
        // Expected: 5

        // Test 5 - All match
        int[] players5 = {1, 1, 1};
        int[] trainers5 = {1, 1, 1};
        System.out.println("Test 5: " + solution.matchPlayersAndTrainers(players5, trainers5));
        // Expected: 3
    }
}
