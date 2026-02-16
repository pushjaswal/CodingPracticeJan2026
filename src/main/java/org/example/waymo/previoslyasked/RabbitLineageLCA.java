package org.example.waymo.previoslyasked;

/**
 * Q12 / LC 236: Lowest Common Ancestor (Waymo Question!)
 *
 * Classic tree recursion problem
 * Find LCA of two nodes in binary tree
 */
public class RabbitLineageLCA {

    // Definition for a binary tree node
    public static class TreeNode {
        int val;
        TreeNode left;
        TreeNode right;
        TreeNode(int x) { val = x; }
    }

    public TreeNode lowestCommonAncestor(TreeNode root, TreeNode p, TreeNode q) {
        // Base cases
        if (root == null) return null;
        if (root == p || root == q) return root;

        // Search in left and right subtrees
        TreeNode left = lowestCommonAncestor(root.left, p, q);
        TreeNode right = lowestCommonAncestor(root.right, p, q);

        // If both subtrees return non-null, current node is LCA
        if (left != null && right != null) {
            return root;
        }

        // Otherwise, return whichever is non-null
        return left != null ? left : right;
    }

    public static void main(String[] args) {
        RabbitLineageLCA solution = new RabbitLineageLCA();

        // Test 1
        //        3
        //       / \
        //      5   1
        //     / \ / \
        //    6  2 0  8
        //      / \
        //     7   4
        TreeNode root1 = new TreeNode(3);
        root1.left = new TreeNode(5);
        root1.right = new TreeNode(1);
        root1.left.left = new TreeNode(6);
        root1.left.right = new TreeNode(2);
        root1.right.left = new TreeNode(0);
        root1.right.right = new TreeNode(8);
        root1.left.right.left = new TreeNode(7);
        root1.left.right.right = new TreeNode(4);

        TreeNode p1 = root1.left;  // 5
        TreeNode q1 = root1.right; // 1
        System.out.println("Test 1: " + solution.lowestCommonAncestor(root1, p1, q1).val);
        // Expected: 3

        // Test 2
        TreeNode p2 = root1.left;              // 5
        TreeNode q2 = root1.left.right.right;  // 4
        System.out.println("Test 2: " + solution.lowestCommonAncestor(root1, p2, q2).val);
        // Expected: 5

        // Test 3
        TreeNode p3 = root1.left.left;       // 6
        TreeNode q3 = root1.left.right;      // 2
        System.out.println("Test 3: " + solution.lowestCommonAncestor(root1, p3, q3).val);
        // Expected: 5

        // Test 4: Simple tree
        //    1
        //   /
        //  2
        TreeNode root2 = new TreeNode(1);
        root2.left = new TreeNode(2);
        System.out.println("Test 4: " + solution.lowestCommonAncestor(root2, root2, root2.left).val);
        // Expected: 1
    }
}
