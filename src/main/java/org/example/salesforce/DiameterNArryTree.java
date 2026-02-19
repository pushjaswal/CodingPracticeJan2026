package org.example.salesforce;

import java.util.ArrayList;
import java.util.List;

public class DiameterNArryTree {
    class Node {
        public int val;
        public List<Node> children;


        public Node() {
            children = new ArrayList<Node>();
        }

        public Node(int _val) {
            val = _val;
            children = new ArrayList<Node>();
        }

        public Node(int _val,ArrayList<Node> _children) {
            val = _val;
            children = _children;
        }
    };

    int diameter = 0;

    public int diameter(Node root) {
        if(root == null) return 0;
        dfs(root);
        return diameter;
    }

    private int dfs(Node root) {

        if(root == null) return 0;

        int longest = 0;
        int secondLongest = 0;

        for(Node child: root.children) {
            int depth = dfs(child);
            if(depth > longest) {
                secondLongest = longest;
                longest = depth;
            } else if(depth > secondLongest) secondLongest = depth;
        }

        diameter = Math.max(diameter, longest + secondLongest);
        return longest + 1;
    }

}
