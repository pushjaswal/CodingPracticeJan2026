package org.example.openai.cleanup.practice;

import java.util.ArrayList;
import java.util.List;

public class ClusterNode {
    String id;
    ClusterNode parent;  // null if root
    List<ClusterNode> children = new ArrayList<>();

    public ClusterNode(String id) {
        this.id = id;
    }

    public void addChild(ClusterNode child) {
        children.add(child);
        child.parent = this;
    }

    /**
     * Task 1: Count total machines in the cluster
     * Only the ROOT node should call this.
     * Each node can only communicate with parent/children.
     *
     * @return total count of all nodes in the tree
     */
    public int countTotalMachines() {
        // TODO: Implement
        return 0;
    }

    /**
     * Task 2: Build topology string
     * Only the ROOT node should call this.
     *
     * @return string like "A(B(D),C)" representing the tree structure
     */
    public String buildTopologyString() {
        // TODO: Implement
        return "";
    }

    public static void main(String[] args) {
        // Build tree:
        //       A
        //      / \
        //     B   C
        //    /
        //   D

        ClusterNode a = new ClusterNode("A");
        ClusterNode b = new ClusterNode("B");
        ClusterNode c = new ClusterNode("C");
        ClusterNode d = new ClusterNode("D");

        a.addChild(b);
        a.addChild(c);
        b.addChild(d);

        System.out.println("Total machines: " + a.countTotalMachines());  // Should print 4
        System.out.println("Topology: " + a.buildTopologyString());       // Should print A(B(D),C)
    }
}
