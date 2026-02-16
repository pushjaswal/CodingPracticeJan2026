package org.example.waymo.previoslyasked;

import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;

public class NThGoodNumber {

    public int nthGoodNumber(int n) {

        PriorityQueue<Long> minHeap = new PriorityQueue<>();
        Set<Long> seen = new HashSet<>();

        int[] factors = {2, 3, 5};

        minHeap.offer(1L);
        seen.add(1L);

        long current = 1L;

        for(int i = 0; i < n; i++) {

            current = minHeap.poll();

            for(int num: factors) {
                long newNum = current * num;

                if(seen.add(newNum)) minHeap.offer(newNum);
            }
        }

        return (int) current;
    }

    public static void main(String[] args) {

        NThGoodNumber solution = new NThGoodNumber();

        System.out.println("n=1: " + solution.nthGoodNumber(1));    // 1
        System.out.println("n=2: " + solution.nthGoodNumber(2));    // 2
        System.out.println("n=3: " + solution.nthGoodNumber(3));    // 3
        System.out.println("n=4: " + solution.nthGoodNumber(4));    // 4
        System.out.println("n=5: " + solution.nthGoodNumber(5));    // 5
        System.out.println("n=10: " + solution.nthGoodNumber(10));  // 12
        System.out.println("n=15: " + solution.nthGoodNumber(15));  // 24
        System.out.println("n=20: " + solution.nthGoodNumber(20));  // 36

    }
}