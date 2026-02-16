package org.example.waymo.previoslyasked;

/**
 * Q23 / LC 33: Search in Rotated Sorted Array (Waymo Question!)
 *
 * Modified Binary Search
 * Key: Determine which half is sorted, then decide direction
 */
public class SearchRotatedSortedArray {

    public int search(int[] nums, int target) {
        int left = 0;
        int right = nums.length - 1;

        while (left <= right) {
            int mid = left + (right - left) / 2;

            // Found target
            if (nums[mid] == target) {
                return mid;
            }

            // Determine which half is sorted
            if (nums[left] <= nums[mid]) {
                // Left half is sorted
                if (nums[left] <= target && target < nums[mid]) {
                    // Target is in sorted left half
                    right = mid - 1;
                } else {
                    // Target is in right half
                    left = mid + 1;
                }
            } else {
                // Right half is sorted
                if (nums[mid] < target && target <= nums[right]) {
                    // Target is in sorted right half
                    left = mid + 1;
                } else {
                    // Target is in left half
                    right = mid - 1;
                }
            }
        }

        return -1;  // Not found
    }

    public static void main(String[] args) {
        SearchRotatedSortedArray solution = new SearchRotatedSortedArray();

        // Test 1
        System.out.println("Test 1: " + solution.search(new int[]{4,5,6,7,0,1,2}, 0));
        // Expected: 4

        // Test 2
        System.out.println("Test 2: " + solution.search(new int[]{4,5,6,7,0,1,2}, 3));
        // Expected: -1

        // Test 3
        System.out.println("Test 3: " + solution.search(new int[]{1}, 0));
        // Expected: -1

        // Test 4
        System.out.println("Test 4: " + solution.search(new int[]{1}, 1));
        // Expected: 0

        // Test 5
        System.out.println("Test 5: " + solution.search(new int[]{3,1}, 1));
        // Expected: 1

        // Test 6
        System.out.println("Test 6: " + solution.search(new int[]{4,5,6,7,8,1,2,3}, 8));
        // Expected: 4

        // Test 7 - No rotation
        System.out.println("Test 7: " + solution.search(new int[]{1,2,3,4,5}, 3));
        // Expected: 2

        // Test 8 - Target at pivot
        System.out.println("Test 8: " + solution.search(new int[]{4,5,6,7,0,1,2}, 4));
        // Expected: 0
    }
}
