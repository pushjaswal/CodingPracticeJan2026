package org.example.waymo;

import java.util.Map;
import java.util.TreeMap;

public class Sidewalk {

    private final TreeMap<Double, Double> intervals = new TreeMap<>();
    private double totalWetLength = 0;


    public boolean addDrop(double position) {

        double start = Math.max(0, position - 0.5);
        double TARGET = 100.0;
        double end = Math.min(TARGET, position + 0.5);

        Map.Entry<Double, Double> prev = intervals.floorEntry(start);
        if(prev != null && prev.getValue() >= start) {
            start = prev.getKey();
            end = Math.max(end, prev.getValue());

            totalWetLength -= prev.getValue() - prev.getKey();
            intervals.remove(prev.getKey());
        }

        Map.Entry<Double, Double> next = intervals.ceilingEntry(start);
        while (next != null && next.getKey() <= end) {
            end = Math.max(end, next.getValue());
            totalWetLength -= next.getValue() - next.getKey();
            intervals.remove(next.getKey());

            next = intervals.ceilingEntry(start);
        }

        intervals.put(start, end);
        totalWetLength += (end - start);

        return totalWetLength >= TARGET;
    }

    public static void main(String[] args) {
        Sidewalk sw = new Sidewalk();

        // Case 1: Drop at the very beginning
        // Range: [0.0, 1.0]
        System.out.println("Drop at 0.5: " + sw.addDrop(0.5)); // Expected: false

        // Case 2: Drop far away
        // Range: [10.0, 11.0]
        System.out.println("Drop at 10.5: " + sw.addDrop(10.5)); // Expected: false

        // Case 3: Overlapping with the first drop
        // Range: [0.8, 1.8] -> Merges with [0, 1] to become [0, 1.8]
        System.out.println("Drop at 1.3: " + sw.addDrop(1.3)); // Expected: false

        // Case 4: Bridging the gap
        // We have [0, 1.8] and [10, 11].
        // Let's drop a series to fill the space.
        sw.addDrop(3.0); // [2.5, 3.5]
        sw.addDrop(4.0); // [3.5, 4.5] ... this touches the previous one

        // Case 5: The "Clipping" check
        // Drop at 100.5 -> should be clipped to [99.5, 100.0]
        System.out.println("Drop at 100.5: " + sw.addDrop(100.5)); // Expected: false

        // Case 6: Final completion
        // To keep this test short, let's just simulate filling the 100cm
        // by adding drops every 1cm from 0 to 100.
        System.out.println("Filling the rest...");
        boolean finalResult = false;
        for (double i = 0.0; i <= 100.0; i += 1.0) {
            finalResult = sw.addDrop(i);
        }
        System.out.println("Sidewalk fully wet? " + finalResult); // Expected: true
    }

}
