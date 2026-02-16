package org.example.waymo.dynamicprogramming;

import org.example.waymo.graph.combinesgraphpatters.WordSearch;

import java.util.*;

public class WordBreak {

    public boolean wordBreak(String s, List<String> wordDict) {
        Set<String> set = new HashSet<>(wordDict);
        int n = s.length();
        boolean[] dp = new boolean[n + 1];
        dp[0] = true;
        for(int i = 1; i <= n; i++){
            for(int j = 0; j < i; j++) {
                if(dp[j] && set.contains(s.substring(j, i))) {
                    dp[i] = true;
                    break;
                }
            }
        }
        return dp[n];
    }

    public static void main(String[] args) {
        WordBreak solution = new WordBreak();

        System.out.println("Test 1: " + solution.wordBreak(
                "leetcode",
                Arrays.asList("leet", "code")
        )); // Expected: true

        System.out.println("Test 2: " + solution.wordBreak(
                "applepenapple",
                Arrays.asList("apple", "pen")
        )); // Expected: true

        System.out.println("Test 3: " + solution.wordBreak(
                "catsandog",
                Arrays.asList("cats", "dog", "sand", "and", "cat")
        )); // Expected: false

        System.out.println("Test 4: " + solution.wordBreak(
                "cars",
                Arrays.asList("car", "ca", "rs")
        )); // Expected: true

        System.out.println("Test 5: " + solution.wordBreak(
                "a",
                Arrays.asList("a")
        )); // Expected: true

        System.out.println("Test 6: " + solution.wordBreak(
                "",
                Arrays.asList("a")
        )); // Expected: true (empty string)
    }
}
