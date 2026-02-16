package org.example.waymo.previoslyasked;

import java.util.Arrays;

public class WildCardMatching {

    public boolean isMatch(String s, String p) {
        if(s == null || p == null) return false;
        if(s.isBlank() || p.isBlank()) return false;
        int m = s.length();
        int n = p.length();
        boolean[][] dp = new boolean[m + 1][n + 1];
        dp[0][0] = true;
        for(int i = 1; i <= n; i++) {
            if(p.charAt(i - 1) == '*')
                dp[0][i] = dp[0][i - 1];
        }
        for(int i = 1; i <= m; i++) {
            for(int j = 1; j <= n; j++) {
                char sChar = s.charAt(i - 1);
                char pChar = p.charAt(j - 1);
                if(pChar == '*') {
                    dp[i][j] = dp[i][j - 1] || dp[i - 1][j];
                } else if(pChar == '?' || pChar == sChar) {
                    dp[i][j] = dp[i - 1][j - 1];
                }
            }
         }
        return dp[m][n];
    }

    public static void main(String[] args) {
        WildCardMatching solution = new WildCardMatching();

        // Test 1
        System.out.println("Test 1: " + solution.isMatch("aa", "a"));
        // Expected: false

        // Test 2
        System.out.println("Test 2: " + solution.isMatch("aa", "*"));
        // Expected: true

        // Test 3
        System.out.println("Test 3: " + solution.isMatch("cb", "?a"));
        // Expected: false

        // Test 4
        System.out.println("Test 4: " + solution.isMatch("adceb", "*a*b"));
        // Expected: true

        // Test 5
        System.out.println("Test 5: " + solution.isMatch("acdcb", "a*c?b"));
        // Expected: false

        // Test 6
        System.out.println("Test 6: " + solution.isMatch("abcdef", "a*f"));
        // Expected: true

        // Test 7
        System.out.println("Test 7: " + solution.isMatch("abc", "a?c"));
        // Expected: true

        // Test 8
        System.out.println("Test 8: " + solution.isMatch("", "*"));
        // Expected: true

        // Test 9
        System.out.println("Test 9: " + solution.isMatch("abc", "***"));
        // Expected: true
    }

}
