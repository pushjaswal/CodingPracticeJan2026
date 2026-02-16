package org.example.openai.coding.iterator;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Stack;

public class NestedResumableIterator implements Iterator<Integer> {

    public interface NestedInteger {
        boolean isInteger();
        Integer getInteger();
        List<NestedInteger> getList();
    }

    private static class Cursor {
        List<NestedInteger> list;
        int index;

        Cursor(List<NestedInteger> list, int index) {
            this.list = list;
            this.index = index;
        }
    }

    private final Stack<Cursor> stack = new Stack<>();

    public NestedResumableIterator(List<NestedInteger> nestedList) {
        stack.push(new Cursor(nestedList, 0));
    }

    @Override
    public boolean hasNext() {
        while (!stack.isEmpty()) {
            Cursor top = stack.peek();

            // 1. If current list is exhausted, pop it (move up)
            if(top.index >= top.list.size()) {
                stack.pop();
                continue;
            }

            NestedInteger current = top.list.get(top.index);

            // 2. If it's an Integer, we found it!
            if(current.isInteger()) {
                return true;
            }

            // 3. If it's a List, drill down!
            // IMPORTANT: Advance the current pointer so we don't process this list again when we pop back.
            top.index++;
            stack.push(new Cursor(current.getList(), 0));
        }
        return false;
    }

    @Override
    public Integer next() {
        // hasNext() has already prepared the stack so top is pointing to an Integer
        if (!hasNext()) throw new NoSuchElementException();

        Cursor top = stack.peek();
        NestedInteger result = top.list.get(top.index);

        // Move pointer for next time
        top.index++;
        return result.getInteger();
    }

    public String save() {
        StringBuilder sb = new StringBuilder();
        for(Cursor c: stack) {
            if(!sb.isEmpty()) sb.append(",");
            sb.append(c.index);
        }
        return sb.toString();
    }

    public void load(String state) {
        if(state == null || state.isEmpty()) return;

        String[] parts = state.split(",");

        List<NestedInteger> currentList = stack.firstElement().list;

        stack.clear();

        for(int i = 0; i < parts.length; i++) {
            int index = Integer.parseInt(parts[i]);

            stack.push(new Cursor(currentList, index));

            if(i < parts.length - 1) {
                NestedInteger item = currentList.get(index - 1);
                currentList = item.getList();
            }
        }

    }

}
