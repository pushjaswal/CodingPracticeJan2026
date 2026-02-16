package org.example.waymo.dynamicprogramming;

public class PartitionEqualSubsetSum {

    public boolean canPartition(int[] nums) {
        int sum = 0;
        for(int num: nums) sum += num;
        if(sum % 2 == 1) return false;
        int target = sum/2;
        boolean[] dp = new boolean[target + 1];
        dp[0] = true;
        for(int num: nums) {
            for(int j = target; j >= num; j--) {
                dp[j] = dp[j] || dp[j - num];
            }
        }
        return dp[target];
    }

    public static void main(String[] args) {
        PartitionEqualSubsetSum solution = new PartitionEqualSubsetSum();

        System.out.println("Test 1: " + solution.canPartition(
                new int[]{1,5,11,5}
        )); // Expected: true

        System.out.println("Test 2: " + solution.canPartition(
                new int[]{1,2,3,5}
        )); // Expected: false

        System.out.println("Test 3: " + solution.canPartition(
                new int[]{1,2,5}
        )); // Expected: false

        System.out.println("Test 4: " + solution.canPartition(
                new int[]{2,2,1,1}
        )); // Expected: true

        System.out.println("Test 5: " + solution.canPartition(
                new int[]{100}
        )); // Expected: false (single element)

        System.out.println("Test 6: " + solution.canPartition(
                new int[]{1,1}
        )); // Expected: true

    }

}
