package org.example.waymo.previoslyasked;

import java.util.*;

public class FirstUnique {
    private Set<Integer> uniqueElements;
    private Map<Integer, Integer> counts;

    public FirstUnique(int[] nums) {
        // LinkedHashSet keeps the elements in the order they were inserted
        uniqueElements = new LinkedHashSet<>();
        counts = new HashMap<>();

        for (int num : nums) {
            add(num);
        }
    }

    public int showFirstUnique() {
        if (uniqueElements.isEmpty()) {
            return -1;
        }
        // The first element in the iterator is the oldest unique element
        return uniqueElements.iterator().next();
    }

    public void add(int value) {
        int count = counts.getOrDefault(value, 0);

        if (count == 0) {
            // First time seeing it
            counts.put(value, 1);
            uniqueElements.add(value);
        } else if (count == 1) {
            // Second time seeing it - no longer unique
            counts.put(value, 2);
            uniqueElements.remove(value);
        } else {
            // Already known to be non-unique
            counts.put(value, count + 1);
        }
    }

    public static void main(String[] args) {
        // Test 1
        System.out.println("=== Test 1 ===");
        FirstUnique firstUnique1 = new FirstUnique(new int[]{2, 3, 5});
        System.out.println(firstUnique1.showFirstUnique()); // 2
        firstUnique1.add(5);
        System.out.println(firstUnique1.showFirstUnique()); // 2
        firstUnique1.add(2);
        System.out.println(firstUnique1.showFirstUnique()); // 3
        firstUnique1.add(3);
        System.out.println(firstUnique1.showFirstUnique()); // -1

        // Test 2
        System.out.println("\n=== Test 2 ===");
        FirstUnique firstUnique2 = new FirstUnique(new int[]{7,7,7,7,7,7});
        System.out.println(firstUnique2.showFirstUnique()); // -1
        firstUnique2.add(7);
        System.out.println(firstUnique2.showFirstUnique()); // -1
        firstUnique2.add(3);
        System.out.println(firstUnique2.showFirstUnique()); // 3
        firstUnique2.add(3);
        System.out.println(firstUnique2.showFirstUnique()); // -1
        firstUnique2.add(5);
        System.out.println(firstUnique2.showFirstUnique()); // 5

        // Test 3
        System.out.println("\n=== Test 3 ===");
        FirstUnique firstUnique3 = new FirstUnique(new int[]{809});
        System.out.println(firstUnique3.showFirstUnique()); // 809
        firstUnique3.add(809);
        System.out.println(firstUnique3.showFirstUnique()); // -1
    }
}