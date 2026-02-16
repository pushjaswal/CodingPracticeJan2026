package org.example.waymo.previoslyasked;

import java.util.*;

public class IntervalMerging {
    static class Tuple {
        double start, end, val;
        Tuple(double s, double e, double v) {
            this.start = s; this.end = e; this.val = v;
        }
    }

    public List<String> getQuotients(List<Tuple> arr1, List<Tuple> arr2) {
        // 1. Build TreeMaps for O(log N) lookups
        // Key: Start Time, Value: Tuple
        TreeMap<Double, Tuple> map1 = new TreeMap<>();
        TreeMap<Double, Tuple> map2 = new TreeMap<>();
        TreeSet<Double> endpoints = new TreeSet<>();

        for (Tuple t : arr1) {
            map1.put(t.start, t);
            endpoints.add(t.start);
            endpoints.add(t.end);
        }
        for (Tuple t : arr2) {
            map2.put(t.start, t);
            endpoints.add(t.start);
            endpoints.add(t.end);
        }

        List<Double> sortedPoints = new ArrayList<>(endpoints);
        List<String> results = new ArrayList<>();
        double epsilon = 1e-9;

        // 2. Sweep through the timeline
        for (int i = 0; i < sortedPoints.size() - 1; i++) {
            double s = sortedPoints.get(i);
            double e = sortedPoints.get(i + 1);
            double mid = (s + e) / 2.0;

            double v1 = getValueFromMap(map1, mid);
            double v2 = getValueFromMap(map2, mid);

            // 3. Safe Division Logic
            String qStr;
            if (Math.abs(v2) < epsilon) {
                qStr = (Math.abs(v1) < epsilon) ? "0.0" : "Infinity";
            } else {
                double res = v1 / v2;
                // Clean formatting: if it's a whole number, show .0
                qStr = (res == (long) res) ? String.format("%d.0", (long) res) : String.format("%.1f", res);
            }

            results.add(String.format("(%.1f, %.1f, %s)", s, e, qStr));
        }
        return results;
    }

    private double getValueFromMap(TreeMap<Double, Tuple> map, double mid) {
        // Find the interval that starts at or before 'mid'
        Map.Entry<Double, Tuple> entry = map.floorEntry(mid);
        if (entry != null) {
            Tuple t = entry.getValue();
            // Verify 'mid' is actually inside the interval [start, end]
            if (mid <= t.end) {
                return t.val;
            }
        }
        return 0.0;
    }
}
