package org.example.waymo.previoslyasked;

import java.util.*;

public class TrafficManager {

    // Internal class to hold the "State" of a segment of road
    private static class TrafficState {
        double speedSum = 0;
        int carCount = 0;

        TrafficState(int count, double sum) {
            this.carCount = count;
            this.speedSum = sum;
        }

        TrafficState copy() {
            return new TrafficState(this.carCount, this.speedSum);
        }

        double getAverage() {
            return carCount == 0 ? 0 : speedSum / carCount;
        }
    }

    // Map starting_coordinate -> TrafficState (valid until the next key)
    private final TreeMap<Integer, TrafficState> segments = new TreeMap<>();

    public TrafficManager() {
        // Initialize the road as empty starting from coordinate 0
        segments.put(0, new TrafficState(0, 0.0));
    }

    public void add(int start, int end, int speed) {
        update(start, end, speed, 1);
    }

    public void remove(int start, int end, int speed) {
        update(start, end, speed, -1);
    }

    private void update(int start, int end, int speed, int direction) {
        // 1. "Cut" the road at the start and end of our data
        split(start);
        split(end);

        // 2. Apply the data to all segments between start and end
        for (TrafficState state : segments.subMap(start, end).values()) {
            state.carCount += direction;
            state.speedSum += (double) speed * direction;
        }

        // 3. "Heal" the road by merging adjacent segments that are now identical
        merge(start);
        merge(end);
    }

    private void split(int point) {
        if (segments.containsKey(point)) return;

        // Find the segment this point falls into
        Map.Entry<Integer, TrafficState> existing = segments.floorEntry(point);
        // Duplicate the state at this new starting point
        segments.put(point, existing.getValue().copy());
    }

    private void merge(int point) {
        TrafficState current = segments.get(point);
        if (current == null) return;

        // Try to merge with the next segment
        Integer nextKey = segments.higherKey(point);
        if (nextKey != null && isSame(current, segments.get(nextKey))) {
            segments.remove(nextKey);
        }

        // Try to merge current with the previous segment
        Integer prevKey = segments.lowerKey(point);
        if (prevKey != null && isSame(segments.get(prevKey), current)) {
            segments.remove(point);
        }
    }

    private boolean isSame(TrafficState s1, TrafficState s2) {
        return s1.carCount == s2.carCount && Math.abs(s1.speedSum - s2.speedSum) < 1e-9;
    }

    public double query(int point) {
        // Simply find the segment containing the point and get its average
        return segments.floorEntry(point).getValue().getAverage();
    }
}
