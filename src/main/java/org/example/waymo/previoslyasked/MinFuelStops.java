package org.example.waymo.previoslyasked;

import java.util.Collections;
import java.util.PriorityQueue;

public class MinFuelStops {
    public int minRefuelStops(int target, int startFuel, int[][] stations) {

        PriorityQueue<Integer> maxHeap = new PriorityQueue<>(Collections.reverseOrder());

        int stops = 0;
        int currPosition = startFuel;
        int i = 0;

        while (currPosition < target) {
            while (i < stations.length && currPosition <= stations[i][0]) {
                maxHeap.offer(stations[i][1]);
                i++;
            }

            if (maxHeap.isEmpty()) return stops;

            currPosition += maxHeap.poll();
            stops++;
        }


        return stops;
    }

    public static void main(String[] args) {
        MinFuelStops minFuelStops = new MinFuelStops();

        System.out.println(minFuelStops.minRefuelStops(100, 10,
                new int[][]{{10, 60}, {20, 30}, {30, 30}, {60, 40}}));
    }
}
