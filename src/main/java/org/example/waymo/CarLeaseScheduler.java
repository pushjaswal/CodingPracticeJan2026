package org.example.waymo;

import java.util.*;



public class CarLeaseScheduler {

    class Appointment {
        int start;
        int end;

        public Appointment(int start, int end) {
            this.start = start;
            this.end = end;
        }
    }

    public int minCarsRequired(int[][] intervals, int cooldown) {
        if (intervals == null || intervals.length == 0) return 0;

        // 1. Convert to objects and sort by Start Time
        List<Appointment> apps = new ArrayList<>();
        for (int[] interval : intervals) {
            apps.add(new Appointment(interval[0], interval[1]));
        }
        apps.sort(Comparator.comparingInt(a -> a.start));

        // 2. Min-Heap stores the 'Time the car becomes usable again'
        PriorityQueue<Integer> carAvailabilityHeap = new PriorityQueue<>();

        for (Appointment app : apps) {
            // 3. Check if the earliest car is ready (End + Cooldown <= current Start)
            if (!carAvailabilityHeap.isEmpty() && carAvailabilityHeap.peek() <= app.start) {
                // Reuse the car: remove its old 'ready time'
                carAvailabilityHeap.poll();
            }

            // 4. Add the new 'ready time' for this car (End + Cooldown)
            carAvailabilityHeap.offer(app.end + cooldown);
        }

        // The number of elements in the heap is the number of cars needed
        return carAvailabilityHeap.size();
    }
}