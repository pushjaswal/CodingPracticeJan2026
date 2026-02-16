package org.example.waymo.previoslyasked;

import java.util.LinkedList;
import java.util.Queue;

public class ConnectNextInPerfectBinarytree {

    static class Node {
        public int val;
        public Node left;
        public Node right;
        public Node next;

        public Node() {}

        public Node(int val) {
            this.val = val;
        }

        public Node(int val, Node left, Node right, Node next) {
            this.val = val;
            this.left = left;
            this.right = right;
            this.next = next;
        }
    }

    public Node connectO1Space(Node root) {
        if (root == null) return null;

        Node levelStart = root;

        while (levelStart.left != null) {  // While not leaf level
            Node curr = levelStart;

            // Connect all nodes at next level
            while (curr != null) {
                // Connect left child to right child
                curr.left.next = curr.right;

                // Connect right child to next node's left child
                if (curr.next != null) {
                    curr.right.next = curr.next.left;
                }

                curr = curr.next;  // Move to next node in level
            }

            levelStart = levelStart.left;  // Move to next level
        }

        return root;
    }

    public Node connect(Node root) {
        if (root == null) return null;

        Queue<Node> queue = new LinkedList<>();
        queue.offer(root);

        while (!queue.isEmpty()) {
            int levelSize = queue.size();

            // Process all nodes at current level
            for (int i = 0; i < levelSize; i++) {
                Node curr = queue.poll();

                // Connect to next node in level (if not last)
                if (i < levelSize - 1) {
                    curr.next = queue.peek();
                }
                // Last node in level points to null (already set)

                // Add children to queue for next level
                if (curr.left != null) {
                    queue.offer(curr.left);
                }
                if (curr.right != null) {
                    queue.offer(curr.right);
                }
            }
        }

        return root;
    }

    // Helper to print the next pointers
    private void printNextPointers(Node root) {
        Node levelStart = root;

        while (levelStart != null) {
            Node curr = levelStart;
            while (curr != null) {
                System.out.print(curr.val);
                if (curr.next != null) {
                    System.out.print(" -> ");
                } else {
                    System.out.print(" -> NULL");
                }
                curr = curr.next;
            }
            System.out.println();
            levelStart = levelStart.left;
        }
    }

    public static void main(String[] args) {
        ConnectNextInPerfectBinarytree solution = new ConnectNextInPerfectBinarytree();

        // Test 1: Perfect binary tree
        //       1
        //      / \
        //     2   3
        //    / \ / \
        //   4  5 6  7
        Node root1 = new Node(1);
        root1.left = new Node(2);
        root1.right = new Node(3);
        root1.left.left = new Node(4);
        root1.left.right = new Node(5);
        root1.right.left = new Node(6);
        root1.right.right = new Node(7);

        System.out.println("Test 1:");
        solution.connect(root1);
        solution.printNextPointers(root1);
        // Expected:
        // 1 -> NULL
        // 2 -> 3 -> NULL
        // 4 -> 5 -> 6 -> 7 -> NULL

        // Test 2: Single node
        Node root2 = new Node(1);
        System.out.println("\nTest 2:");
        solution.connect(root2);
        solution.printNextPointers(root2);
        // Expected: 1 -> NULL

        // Test 3: Two levels
        Node root3 = new Node(1);
        root3.left = new Node(2);
        root3.right = new Node(3);
        System.out.println("\nTest 3:");
        solution.connect(root3);
        solution.printNextPointers(root3);
        // Expected:
        // 1 -> NULL
        // 2 -> 3 -> NULL
    }
}
