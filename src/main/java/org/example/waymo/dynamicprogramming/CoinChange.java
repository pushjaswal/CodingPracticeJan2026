package org.example.waymo.dynamicprogramming;

import java.util.Arrays;

public class CoinChange {

    public int coinChange(int[] coins, int amount) {
        int[] dp = new int[amount + 1];
        Arrays.fill(dp, amount + 1);
        dp[0] = 0;
        for (int i = 1; i <= amount; i++) {
            for (int coin : coins) {
                if(coin <= i) {
                    dp[i] = Math.min(dp[i], 1 + dp[i - coin]);
                }
            }
        }
        return dp[amount] > amount ? -1 : dp[amount];
    }

    public static void main(String[] args) {
        CoinChange solution = new CoinChange();

        System.out.println("Test 1: " + solution.coinChange(
                new int[]{1,2,5}, 11
        )); // Expected: 3

        System.out.println("Test 2: " + solution.coinChange(
                new int[]{2}, 3
        )); // Expected: -1

        System.out.println("Test 3: " + solution.coinChange(
                new int[]{1}, 0
        )); // Expected: 0

        System.out.println("Test 4: " + solution.coinChange(
                new int[]{1,2,5}, 100
        )); // Expected: 20

        System.out.println("Test 5: " + solution.coinChange(
                new int[]{186,419,83,408}, 6249
        )); // Expected: 20
    }
}

