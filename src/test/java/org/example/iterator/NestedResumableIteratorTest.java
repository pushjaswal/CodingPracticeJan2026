package org.example.iterator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.openai.coding.iterator.NestedResumableIterator;
import org.junit.jupiter.api.Test;

class NestedResumableIteratorTest {

    // Helper implementation for testing
    static class SimpleNestedInteger implements NestedResumableIterator.NestedInteger {

        private Integer val;
        private List<NestedResumableIterator.NestedInteger> list;

        public SimpleNestedInteger(Integer val) {
            this.val = val;
        }

        public SimpleNestedInteger(List<NestedResumableIterator.NestedInteger> list) {
            this.list = list;
        }

        @Override
        public boolean isInteger() {
            return val != null;
        }

        @Override
        public Integer getInteger() {
            return val;
        }

        @Override
        public List<NestedResumableIterator.NestedInteger> getList() {
            return list;
        }
    }

    // Helpers to build the structure [1, [2, 3], 4]
    private SimpleNestedInteger integ(int i) {
        return new SimpleNestedInteger(i);
    }

    private SimpleNestedInteger list(SimpleNestedInteger... items) {
        return new SimpleNestedInteger(Arrays.asList(items));
    }

    @Test
    void testStandardIteration() {
        // [1, [2, 3], 4]
        List<NestedResumableIterator.NestedInteger> input = new ArrayList<>();
        input.add(integ(1));
        input.add(list(integ(2), integ(3)));
        input.add(integ(4));

        NestedResumableIterator iter = new NestedResumableIterator(input);

        List<Integer> result = new ArrayList<>();
        while (iter.hasNext()) {
            result.add(iter.next());
        }

        assertEquals(List.of(1, 2, 3, 4), result);
    }

    @Test
    void testResumeLogic() {
        // [1, [2, 3], 4]
        List<NestedResumableIterator.NestedInteger> input = new ArrayList<>();
        input.add(integ(1));
        input.add(list(integ(2), integ(3)));
        input.add(integ(4));

        NestedResumableIterator iter1 = new NestedResumableIterator(input);

        // Read 1
        assertEquals(1, iter1.next());
        // Read 2 (Inside nested list)
        assertEquals(2, iter1.next());

        // SAVE STATE
        String token = iter1.save();
        System.out.println("Saved Token: " + token); // Expect something like "2,1" (Root idx 2, Sublist idx 1)

        // CREATE NEW ITERATOR
        NestedResumableIterator iter2 = new NestedResumableIterator(input);
        iter2.load(token);

        // RESUME -> Should yield 3, then 4
        assertTrue(iter2.hasNext());
        assertEquals(3, iter2.next());
        assertEquals(4, iter2.next());
        assertFalse(iter2.hasNext());
    }
}
