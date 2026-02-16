package org.example.openai.coding.iterator;

import java.util.Iterator;
import java.util.List;

public class ResumableIterator implements Iterator<Integer> {

    private final List<Integer> data;
    private int index = 0;

    public ResumableIterator(List<Integer> data) {
        this.data = data;
    }

    @Override
    public boolean hasNext() {
        return index < data.size();
    }

    @Override
    public Integer next() {
        return data.get(index++); // Return current and move to next
    }

    public String save() {
        return String.valueOf(index);
    }

    public void load(String state) {
        this.index = Integer.parseInt(state);
    }
}
