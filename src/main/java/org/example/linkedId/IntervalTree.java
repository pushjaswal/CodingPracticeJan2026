package org.example.linkedId;

import java.util.Map;
import java.util.TreeMap;

public class IntervalTree {

    private final TreeMap<Integer, Integer> intervals;
    private int totalCoverage;

    IntervalTree() {
        intervals = new TreeMap<>();
        totalCoverage = 0;
    }

    public void addInterval(int start, int end) {

        int currStart = start;
        int currEnd = end;

        Map.Entry<Integer, Integer> prev = intervals.floorEntry(currStart);
        if(prev != null && prev.getValue() >= currStart) {
            currStart = prev.getKey();
            currEnd = Math.max(currEnd, prev.getValue());

            totalCoverage -= prev.getValue() - prev.getKey();
            intervals.remove(prev.getKey());
        }

        Map.Entry<Integer, Integer> next = intervals.ceilingEntry(currStart);
        while (next != null && next.getKey() <= currEnd) {
            currEnd = Math.max(next.getValue(), currEnd);

            totalCoverage -= next.getValue() - next.getKey();
            intervals.remove(next.getKey());

            next = intervals.ceilingEntry(currStart);
        }

        totalCoverage += currEnd - currStart;
        intervals.put(currStart, currEnd);
    }

    public int getTotalCoverage() {
        return totalCoverage;
    }



    public static void main(String[] args) {
        IntervalTree intervalTree = new IntervalTree();

        intervalTree.addInterval(1,2);
        System.out.println(intervalTree.intervals);
        System.out.println(intervalTree.getTotalCoverage());

        intervalTree.addInterval(3,4);
        System.out.println(intervalTree.intervals);
        System.out.println(intervalTree.getTotalCoverage());

        intervalTree.addInterval(2,6);
        System.out.println(intervalTree.intervals);
        System.out.println(intervalTree.getTotalCoverage());

    }
}
