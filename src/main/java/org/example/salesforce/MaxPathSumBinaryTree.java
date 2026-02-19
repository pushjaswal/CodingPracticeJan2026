package org.example.salesforce;

public class MaxPathSumBinaryTree {

     public class TreeNode {
      int val;
      TreeNode left;
      TreeNode right;
      TreeNode() {}
      TreeNode(int val) { this.val = val; }
      TreeNode(int val, TreeNode left, TreeNode right) {
          this.val = val;
          this.left = left;
          this.right = right;
      }
  }

    int maxSum = 0;

    public int maxPathSum(TreeNode root) {
        maxSum = Integer.MIN_VALUE;
        findMax(root);
        return maxSum;
    }

    private int findMax(TreeNode node) {
        if(node == null) return 0;

        int left = Math.max(0, findMax(node.left));
        int right = Math.max(0, findMax(node.right));

        maxSum = Math.max(maxSum, left + node.val + right);

        return node.val + Math.max(left, right);
    }
}
