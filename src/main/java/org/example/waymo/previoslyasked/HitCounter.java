package org.example.waymo.previoslyasked;

import java.util.ArrayDeque;
import java.util.Deque;

public class HitCounter {

    private final Deque<Integer> hits;

    HitCounter() {
        hits = new ArrayDeque<>();
    }

    void hit(int timestamp) {
        hits.offerLast(timestamp);
    }

    int getHits(int timestamp) {
        while (!hits.isEmpty() && hits.peekFirst() <= timestamp - 300) {
            hits.pollFirst();
        }
        return hits.size();
    }

    static class HitCounterBuckets {
        private int[] times;
        private int[] hits;

        public HitCounterBuckets() {
            times = new int[300];
            hits = new int[300];
        }

        public void hit(int timestamp) {
            int index = timestamp % 300;

            if(times[index] != timestamp) {
                times[index] = timestamp;
                hits[index] = 1;
            } else {
                hits[index]++;
            }
        }

        public int getHits(int timestamp) {
            int total = 0;
            for(int i = 0; i < 300; i++) {
                if(timestamp - times[i] < 300) {
                    total += hits[i];
                }
            }
            return total;
        }
    }

    public static void main(String[] args) {

        System.out.println("=== Testing Queue Approach ===");
        HitCounter counter1 = new HitCounter();
        counter1.hit(1);
        counter1.hit(2);
        counter1.hit(3);
        System.out.println("getHits(4): " + counter1.getHits(4));    // 3
        counter1.hit(300);
        System.out.println("getHits(300): " + counter1.getHits(300)); // 4
        System.out.println("getHits(301): " + counter1.getHits(301)); // 3

        // Test Buckets approach
        System.out.println("\n=== Testing Buckets Approach ===");
        HitCounterBuckets counter2 = new HitCounterBuckets();
        counter2.hit(1);
        counter2.hit(2);
        counter2.hit(3);
        System.out.println("getHits(4): " + counter2.getHits(4));    // 3
        counter2.hit(300);
        System.out.println("getHits(300): " + counter2.getHits(300)); // 4
        System.out.println("getHits(301): " + counter2.getHits(301)); // 3
    }
}
