package org.example.waymo.intervals;

import org.example.waymo.previoslyasked.CanConsolidate;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Map;
import java.util.PriorityQueue;

/**
 *  **LC 253: Meeting Rooms II**
 *
 * This is the **most important** remaining interval problem!
 *
 * **Problem:** Given meeting intervals, find the **minimum number of meeting rooms** required.
 *
 * **Example:**
 * ```
 * Input: [[0,30],[5,10],[15,20]]
 * Output: 2
 *
 * Explanation:
 * Room 1: [0,30]
 * Room 2: [5,10] and [15,20]
 * Need 2 rooms because [0,30] and [5,10] overlap
 */
public class MeetingRoomsII {

    public int minMeetingRooms(int[][] intervals) {

        if(intervals == null || intervals.length == 0) return 0;

        Arrays.sort(intervals, Comparator.comparingInt(a -> a[0]));

        PriorityQueue<Integer> minHeap = new PriorityQueue<>();

        int max = 0;
        for(int i = 0; i < intervals.length; i++) {
            while (!minHeap.isEmpty() && minHeap.peek() <= intervals[i][0]) {
                minHeap.poll();
            }
            minHeap.offer(intervals[i][1]);
            max = Math.max(max, minHeap.size());
        }
        return max;
    }

    public static void main(String[] args) {
        MeetingRoomsII solution = new MeetingRoomsII();

        // Test 1
        System.out.println("Test 1: " + solution.minMeetingRooms(
                new int[][]{{0,30},{5,10},{15,20}}
        )); // Expected: 2

        // Test 2: No overlap
        System.out.println("Test 2: " + solution.minMeetingRooms(
                new int[][]{{7,10},{2,4}}
        )); // Expected: 1

        // Test 3: All overlap
        System.out.println("Test 3: " + solution.minMeetingRooms(
                new int[][]{{1,5},{2,6},{3,7},{4,8}}
        )); // Expected: 4

        // Test 4: Nested meetings
        System.out.println("Test 4: " + solution.minMeetingRooms(
                new int[][]{{1,10},{2,3},{4,5},{6,7}}
        )); // Expected: 2

        // Test 5: Single meeting
        System.out.println("Test 5: " + solution.minMeetingRooms(
                new int[][]{{1,5}}
        )); // Expected: 1

        // Test 6: Back to back
        System.out.println("Test 6: " + solution.minMeetingRooms(
                new int[][]{{1,5},{5,10}}
        )); // Expected: 1
    }

}
