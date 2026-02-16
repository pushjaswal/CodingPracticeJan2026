package org.example.waymo.dynamicprogramming;

public class ClimbingStairs {


    public int climbStairs(int n) {
        if (n < 2) return 1;
        int prevOne = 1;
        int prevTwo = 1;
        for(int i = 2; i <= n; i++) {
             int curr = prevOne + prevTwo;
            prevTwo = prevOne;
            prevOne = curr;
        }
        return prevOne;
    }

    public static void main(String[] args) {
        ClimbingStairs climbingStairs = new ClimbingStairs();

        System.out.println("Test 1: " + climbingStairs.climbStairs(2));  // Expected: 2
        System.out.println("Test 2: " + climbingStairs.climbStairs(3));  // Expected: 3
        System.out.println("Test 3: " + climbingStairs.climbStairs(4));  // Expected: 5
        System.out.println("Test 4: " + climbingStairs.climbStairs(5));  // Expected: 8
        System.out.println("Test 5: " + climbingStairs.climbStairs(1));  // Expected: 1
        System.out.println("Test 6: " + climbingStairs.climbStairs(10)); // Expected: 89

    }
}
