package org.example.waymo.previoslyasked;

import java.util.ArrayList;
import java.util.List;

public class PathSumII {

    public static class Node {
        int val;
        Node left;
        Node right;
        Node(int x) { val = x; }
    }

    public List<List<Integer>> pathSum(Node root, int targetSum) {
        List<List<Integer>> result = new ArrayList<>();
        List<Integer> path = new ArrayList<>();
        dfs(root, targetSum, path, result);
        return result;
    }

    private void dfs(Node node, int targetSum, List<Integer> path, List<List<Integer>> result) {

        if(node == null) return;

        path.add(node.val);

        if(node.left == null && node.right == null && targetSum == node.val) {
            result.add(new ArrayList<>(path));
        }

        dfs(node.left, targetSum - node.val, path, result);
        dfs(node.right, targetSum - node.val, path, result);

        path.removeLast();
    }

    public static void main(String[] args) {
        PathSumII solution = new PathSumII();

        // Test 1: Example from problem
        //        5
        //       / \
        //      4   8
        //     /   / \
        //    11  13  4
        //   /  \    / \
        //  7    2  5   1
        Node root1 = new Node(5);
        root1.left = new Node(4);
        root1.right = new Node(8);
        root1.left.left = new Node(11);
        root1.left.left.left = new Node(7);
        root1.left.left.right = new Node(2);
        root1.right.left = new Node(13);
        root1.right.right = new Node(4);
        root1.right.right.left = new Node(5);
        root1.right.right.right = new Node(1);

        System.out.println("Test 1: " + solution.pathSum(root1, 22));
        // Expected: [[5,4,11,2], [5,8,4,5]]

        // Test 2: No valid paths
        //    1
        //   / \
        //  2   3
        Node root2 = new Node(1);
        root2.left = new Node(2);
        root2.right = new Node(3);

        System.out.println("Test 2: " + solution.pathSum(root2, 5));
        // Expected: []

        // Test 3: Single path
        //    1
        //   /
        //  2
        Node root3 = new Node(1);
        root3.left = new Node(2);

        System.out.println("Test 3: " + solution.pathSum(root3, 3));
        // Expected: [[1,2]]

        // Test 4: Single node
        Node root4 = new Node(5);
        System.out.println("Test 4: " + solution.pathSum(root4, 5));
        // Expected: [[5]]

        // Test 5: Negative values
        //    -2
        //      \
        //      -3
        Node root5 = new Node(-2);
        root5.right = new Node(-3);
        System.out.println("Test 5: " + solution.pathSum(root5, -5));
        // Expected: [[-2,-3]]
    }
}
