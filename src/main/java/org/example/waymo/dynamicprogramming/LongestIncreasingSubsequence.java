package org.example.waymo.dynamicprogramming;

import java.util.Arrays;

public class LongestIncreasingSubsequence {

    // Time: O(N^2) | Space: O(N)
    public int lengthOfLIS(int[] nums) {
        if(nums == null || nums.length == 0) return 0;
        if(nums.length == 1) return 1;
        int n = nums.length;
        int[] dp = new int[n];
        Arrays.fill(dp, 1);
        for(int i = 1; i < n; i++) {
            for(int j = 0; j < i; j++) {
                if(nums[j] < nums[i]) {
                    dp[i] = Math.max(dp[i], dp[j] + 1);
                }
            }
        }
        int max = 0;
        for(int num: dp) max = Math.max(max, num);
        return max;
    }

    public static void main(String[] args) {
        LongestIncreasingSubsequence solution = new LongestIncreasingSubsequence();

        System.out.println("Test 1: " + solution.lengthOfLIS(
                new int[]{10,9,2,5,3,7,101,18}
        )); // Expected: 4

        System.out.println("Test 2: " + solution.lengthOfLIS(
                new int[]{0,1,0,3,2,3}
        )); // Expected: 4

        System.out.println("Test 3: " + solution.lengthOfLIS(
                new int[]{7,7,7,7,7,7,7}
        )); // Expected: 1

        System.out.println("Test 4: " + solution.lengthOfLIS(
                new int[]{1,3,6,7,9,4,10,5,6}
        )); // Expected: 6

        System.out.println("Test 5: " + solution.lengthOfLIS(
                new int[]{1}
        )); // Expected: 1
    }
}
