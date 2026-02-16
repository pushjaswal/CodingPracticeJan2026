package org.example.waymo;

public class MovingAverageCircular {

    private final int[] window;
    private int head = 0;
    private int count = 0;
    private long sum = 0;

    MovingAverageCircular(int size) {
        window = new int[size];
    }

    public double next(int val) {
        if (count < window.length) {
            count++;
        } else {
            sum -= window[head];
        }
        sum += val;
        window[head] = val;
        head = (head + 1) % window.length;

        return (double) sum/count;
    }

    public static void main(String[] args) {
        MovingAverageCircular movingAverage = new MovingAverageCircular(3);
        System.out.println(movingAverage.next(1));
        System.out.println(movingAverage.next(10));
        System.out.println(movingAverage.next(3));
        System.out.println(movingAverage.next(5));
    }
}
