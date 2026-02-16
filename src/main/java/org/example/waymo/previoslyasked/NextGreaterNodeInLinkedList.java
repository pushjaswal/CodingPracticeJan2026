package org.example.waymo.previoslyasked;

import java.util.*;

/**
 * Q5 / LC 1019: Next Greater Node In Linked List (Waymo Question!)
 *
 * Monotonic stack pattern (same as Daily Temperatures!)
 * Convert to array first for simplicity
 */
public class NextGreaterNodeInLinkedList {

    // Definition for singly-linked list
    public static class ListNode {
        int val;
        ListNode next;
        ListNode() {}
        ListNode(int val) { this.val = val; }
        ListNode(int val, ListNode next) { this.val = val; this.next = next; }
    }

    public int[] nextLargerNodes(ListNode head) {
        // Step 1: Convert linked list to array
        List<Integer> values = new ArrayList<>();
        ListNode curr = head;
        while (curr != null) {
            values.add(curr.val);
            curr = curr.next;
        }

        int n = values.size();
        int[] result = new int[n];  // Defaults to 0

        // Step 2: Use monotonic stack (same as Daily Temperatures!)
        Stack<Integer> stack = new Stack<>();  // Store indices

        for (int i = 0; i < n; i++) {
            // While current value is greater than stack top
            while (!stack.isEmpty() && values.get(stack.peek()) < values.get(i)) {
                int prevIndex = stack.pop();
                result[prevIndex] = values.get(i);  // Found next greater!
            }
            stack.push(i);
        }

        // Elements still in stack have no next greater (already 0)

        return result;
    }

    // Helper to create linked list from array
    private static ListNode createList(int[] values) {
        if (values.length == 0) return null;
        ListNode head = new ListNode(values[0]);
        ListNode curr = head;
        for (int i = 1; i < values.length; i++) {
            curr.next = new ListNode(values[i]);
            curr = curr.next;
        }
        return head;
    }

    public static void main(String[] args) {
        NextGreaterNodeInLinkedList solution = new NextGreaterNodeInLinkedList();

        // Test 1
        ListNode head1 = createList(new int[]{2, 1, 5});
        System.out.println("Test 1: " + Arrays.toString(solution.nextLargerNodes(head1)));
        // Expected: [5, 5, 0]

        // Test 2
        ListNode head2 = createList(new int[]{2, 7, 4, 3, 5});
        System.out.println("Test 2: " + Arrays.toString(solution.nextLargerNodes(head2)));
        // Expected: [7, 0, 5, 5, 0]

        // Test 3
        ListNode head3 = createList(new int[]{1, 7, 5, 1, 9, 2, 5, 1});
        System.out.println("Test 3: " + Arrays.toString(solution.nextLargerNodes(head3)));
        // Expected: [7, 9, 9, 9, 0, 5, 0, 0]

        // Test 4 - Single node
        ListNode head4 = createList(new int[]{5});
        System.out.println("Test 4: " + Arrays.toString(solution.nextLargerNodes(head4)));
        // Expected: [0]

        // Test 5 - All decreasing
        ListNode head5 = createList(new int[]{5, 4, 3, 2, 1});
        System.out.println("Test 5: " + Arrays.toString(solution.nextLargerNodes(head5)));
        // Expected: [0, 0, 0, 0, 0]
    }
}