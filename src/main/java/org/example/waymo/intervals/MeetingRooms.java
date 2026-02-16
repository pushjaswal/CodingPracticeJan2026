package org.example.waymo.intervals;

import java.util.Arrays;
import java.util.Comparator;

public class MeetingRooms {

    public boolean canAttendMeetings(int[][] intervals) {

        if(intervals == null || intervals.length == 0) return true;

        Arrays.sort(intervals, Comparator.comparingInt(a -> a[0]));

        for(int i = 1; i < intervals.length; i++) {
            if (intervals[i][0] < intervals[i - 1][1]) return false;
        }

        return true;
    }

    public static void main(String[] args) {
        MeetingRooms solution = new MeetingRooms();

        // Test 1: Overlapping meetings
        System.out.println("Test 1: " + solution.canAttendMeetings(
                new int[][]{{0,30},{5,10},{15,20}}
        )); // Expected: false

        // Test 2: No overlap
        System.out.println("Test 2: " + solution.canAttendMeetings(
                new int[][]{{7,10},{2,4}}
        )); // Expected: true

        // Test 3: Touching is OK
        System.out.println("Test 3: " + solution.canAttendMeetings(
                new int[][]{{1,5},{5,10}}
        )); // Expected: true

        // Test 4: Empty
        System.out.println("Test 4: " + solution.canAttendMeetings(
                new int[][]{}
        )); // Expected: true

        // Test 5: Single meeting
        System.out.println("Test 5: " + solution.canAttendMeetings(
                new int[][]{{1,5}}
        )); // Expected: true

        // Test 6: Multiple overlaps
        System.out.println("Test 6: " + solution.canAttendMeetings(
                new int[][]{{1,5},{2,6},{3,7}}
        )); // Expected: false
    }
}
