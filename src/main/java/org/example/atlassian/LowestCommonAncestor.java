package org.example.atlassian;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

public class LowestCommonAncestor {
    public class TreeNode {
      int val;
      TreeNode left;
      TreeNode right;
      TreeNode(int x) { val = x; }
    }

    public TreeNode lowestCommonAncestor(TreeNode root, TreeNode[] nodes) {
        Set<TreeNode> targetNodes = Arrays.stream(nodes).collect(Collectors.toSet());

        return dfs(root, targetNodes);
    }

    private TreeNode dfs(TreeNode root, Set<TreeNode> targetNodes) {

        if(root == null) return null;

        if(targetNodes.contains(root)) return root;

        TreeNode left = dfs(root.left, targetNodes);
        TreeNode right = dfs(root.right, targetNodes);

        if(left != null && right != null) return root;
        return left != null ? left : right;
    }
}


