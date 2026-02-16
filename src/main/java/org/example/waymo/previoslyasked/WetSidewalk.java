package org.example.waymo.previoslyasked;

import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeMap;

/**
 * Problem: Wet Sidewalk (Q2 - Actual Waymo Question)This is a real Waymo interview question and it's a beautiful interval management problem!Problem StatementYou need to write a function that tells you whether a 1 meter (100 cm) sidewalk is completely wet after each raindrop falls.Sidewalk model:
 *
 * The sidewalk is a line from 0 cm to 100 cm
 * Each raindrop wets exactly 1 cm of the sidewalk
 * The raindrop is given as a floating-point position that marks the center of the wet segment
 * The wet segment therefore runs from position - 0.5 to position + 0.5
 * If the segment would extend past the ends of the sidewalk, it is clipped to 0 or 100
 * Persistence:
 *
 * Once a part of the sidewalk becomes wet, it stays wet
 * Drops can overlap or just touch; touching at an endpoint counts as continuous coverage
 */
public class WetSidewalk {

    private double totalWet;
    private final TreeMap<Double, Double> intervals;

    WetSidewalk() {
        totalWet = 0;
        intervals = new TreeMap<>();
    }

    boolean addDrop(double position) {

        double start = position - 0.5;
        double end = position + 0.5;

        if (start < 0.0) start = 0.0;
        if (end > 100) end = 100.0;

        Entry<Double, Double> prev = intervals.floorEntry(start);
        if(prev != null && prev.getValue() >= start) {
            start = Math.min(start, prev.getKey());
            end = Math.max(prev.getValue(), end);
            totalWet -= prev.getValue() - prev.getKey();
            intervals.remove(prev.getKey());
        }

        Entry<Double, Double> next = intervals.ceilingEntry(start);
        while (next != null && next.getKey() <= end) {
            start = Math.min(start, next.getKey());
            end = Math.max(end, next.getValue());
            totalWet -= next.getValue() - next.getKey();
            intervals.remove(next.getKey());

            next = intervals.ceilingEntry(start);
        }

        totalWet += end - start;
        intervals.put(start, end);

        return totalWet == 100.0;
    }

    public static void main(String[] args) {
        WetSidewalk sidewalk = new WetSidewalk();

        // Test 1: Simple drops
        System.out.println("Drop at 10: " + sidewalk.addDrop(10.0)); // false
        System.out.println("Drop at 11: " + sidewalk.addDrop(11.0)); // false (merged)
        System.out.println("Drop at 50: " + sidewalk.addDrop(50.0)); // false

        // Test 2: Edge clipping
        WetSidewalk sidewalk2 = new WetSidewalk();
        System.out.println("Drop at 0: " + sidewalk2.addDrop(0.0));   // false
        System.out.println("Drop at 100: " + sidewalk2.addDrop(100.0)); // false

        // Test 3: Complete coverage (this will take a while!)
        WetSidewalk sidewalk3 = new WetSidewalk();
        boolean result = false;
        for (double pos = 0.5; pos <= 99.5; pos += 1.0) {
            result = sidewalk3.addDrop(pos);
        }
        System.out.println("Full coverage: " + result); // true
    }
}
