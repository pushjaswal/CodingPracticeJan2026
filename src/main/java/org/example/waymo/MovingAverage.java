package org.example.waymo;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Given a stream of integers and a window size k, implement a class that calculates the moving
 * average of the last k values in the stream.
 */
public class MovingAverage {

    private final Deque<Integer> stream = new ArrayDeque<>();
    private final int size;
    private long sum;

    public MovingAverage (int size) {
        this.size = size;
        sum = 0;
    }

    public double next(int val) {

        stream.offer(val);
        sum += val;

        if(stream.size() > size) {
            sum -= stream.pollFirst();
        }

        return (double) sum/stream.size();
    }

    public static void main(String[] args) {
        MovingAverage movingAverage = new MovingAverage(3);
        System.out.println(movingAverage.next(1));
        System.out.println(movingAverage.next(10));
        System.out.println(movingAverage.next(3));
        System.out.println(movingAverage.next(5));
    }
}

