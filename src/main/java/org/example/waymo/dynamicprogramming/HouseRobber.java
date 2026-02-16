package org.example.waymo.dynamicprogramming;

import java.util.Arrays;

public class HouseRobber {

    public int rob(int[] nums) {
        if(nums.length == 0) return 0;
        if(nums.length == 1) return nums[0];
        if(nums.length == 2) return Math.max(nums[0], nums[1]);

        int n = nums.length;
        int prevOne = Math.max(nums[0], nums[1]);
        int prevTwo = nums[0];

        for(int i = 2; i < n; i++) {
            int curr = Math.max(prevOne, prevTwo + nums[i]);
            prevTwo = prevOne;
            prevOne = curr;
        }
        return prevOne;
    }

    public static void main(String[] args) {
        HouseRobber houseRobber = new HouseRobber();

        System.out.println(houseRobber.rob(new int[] {1,2,3,1}));
        System.out.println("Test 1: " + houseRobber.rob(new int[]{1,2,3,1}));
        // Expected: 4 (rob house 0 and 2: 1 + 3 = 4)

        System.out.println("Test 2: " + houseRobber.rob(new int[]{2,7,9,3,1}));
        // Expected: 12 (rob house 0, 2, 4: 2 + 9 + 1 = 12)

        System.out.println("Test 3: " + houseRobber.rob(new int[]{2,1,1,2}));
        // Expected: 4 (rob house 0 and 3: 2 + 2 = 4)

        System.out.println("Test 4: " + houseRobber.rob(new int[]{5}));
        // Expected: 5 (only one house)

        System.out.println("Test 5: " + houseRobber.rob(new int[]{5,3}));
        // Expected: 5 (rob house 0)

        System.out.println("Test 6: " + houseRobber.rob(new int[]{2,1,1,2,6,10,1}));
        // Expected: 20 (rob house 0,3,5: 2+2+6+10=20)
    }
}
