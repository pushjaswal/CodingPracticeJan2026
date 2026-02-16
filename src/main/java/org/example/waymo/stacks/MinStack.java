package org.example.waymo.stacks;

import org.example.waymo.previoslyasked.MinFuelStops;

import java.util.Stack;

public class MinStack {

    private final Stack<Long> stack;
    private long min;

    MinStack() {
        stack = new Stack<>();
        min = Integer.MAX_VALUE;
    }

    public void push(int val) {
        if(stack.isEmpty()) {
            stack.push((long) val);
            min = val;
            return;
        }
        if (val < min) {
            long encode = val * 2L - min;
            stack.push(encode);
            min = val;
        } else {
            stack.push((long) val);
        }
    }

    public void pop() {
        if(stack.isEmpty()) return;

        long top = stack.pop();
        if (top < min) min = 2 * min - top;
    }

    public int top() {
        long top = stack.peek();

        if(top < min) return (int) min;
        return (int) top;
    }

    public int getMin() {
        return (int) min;
    }
}
