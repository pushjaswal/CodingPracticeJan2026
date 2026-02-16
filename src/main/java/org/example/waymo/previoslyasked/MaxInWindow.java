package org.example.waymo.previoslyasked;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

public class MaxInWindow {

    public int[] maxSlidingWindow(int[] nums, int k) {

        if(nums == null || nums.length == 0) return new int[]{};

        int n = nums.length;
        Deque<Integer> deque = new ArrayDeque<>();
        int[] result = new int[n - k + 1];

        for(int i = 0; i < n; i++) {
            if(!deque.isEmpty() && deque.peekFirst() < i - k + 1) {
                deque.pollFirst();
            }

            while (!deque.isEmpty() && nums[deque.peekLast()] <= nums[i]) {
                deque.pollLast();
            }

            deque.offerLast(i);

            if(i >= k - 1) {
                result[i - k + 1] = nums[deque.peekFirst()];
            }
        }

        return result;
    }

    public static void main(String[] args) {

        MaxInWindow solution = new MaxInWindow();


        // Test 1
        int[] nums1 = {1,3,-1,-3,5,3,6,7};
        int k1 = 3;
        System.out.println("Test 1: " + Arrays.toString(solution.maxSlidingWindow(nums1, k1)));
        // Expected: [3,3,5,5,6,7]

        // Test 2
        int[] nums2 = {1};
        int k2 = 1;
        System.out.println("Test 2: " + Arrays.toString(solution.maxSlidingWindow(nums2, k2)));
        // Expected: [1]

        // Test 3
        int[] nums3 = {1,-1};
        int k3 = 1;
        System.out.println("Test 3: " + Arrays.toString(solution.maxSlidingWindow(nums3, k3)));
        // Expected: [1,-1]

        // Test 4
        int[] nums4 = {9,11};
        int k4 = 2;
        System.out.println("Test 4: " + Arrays.toString(solution.maxSlidingWindow(nums4, k4)));
        // Expected: [11]

        // Test 5
        int[] nums5 = {4,-2};
        int k5 = 2;
        System.out.println("Test 5: " + Arrays.toString(solution.maxSlidingWindow(nums5, k5)));
        // Expected: [4]
    }
}
