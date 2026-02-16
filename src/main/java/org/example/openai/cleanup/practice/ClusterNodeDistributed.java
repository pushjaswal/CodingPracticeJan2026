package org.example.openai.cleanup.practice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClusterNodeDistributed {
    String id;
    String parentId;  // null if root
    List<String> childrenIds = new ArrayList<>();

    // State for counting
    int pendingResponses = 0;
    int subtreeCount = 0;
    String requestId = null;  // For idempotency (follow-up)
    static Map<String, ClusterNodeDistributed> nodeRegistry = new HashMap<>();

    public ClusterNodeDistributed(String id) {
        this.id = id;
        nodeRegistry.put(id, this);
    }

    public void addChild(String childId) {
        childrenIds.add(childId);
    }

    public void setParent(String parentId) {
        this.parentId = parentId;
    }

    /**
     * Called when this node receives a message
     * @param fromNodeId - who sent the message (null if external trigger to root)
     * @param message - the message content (e.g., "COUNT_REQUEST", "COUNT_RESPONSE:5")
     */
    public void receiveMessage(String fromNodeId, String message) {

        if(message.equals("COUNT_REQUEST")) {
            String reqId = message.split(":")[1];

            if(reqId.equals(requestId)) {
                System.out.println("  [" + id + "] ignoring duplicate request: " + reqId);
                return;
            }

            this.requestId = reqId;

            if (childrenIds.isEmpty()) {
                if (parentId != null)
                    sendMessage(fromNodeId, "COUNT_RESPONSE:1");
                else
                    System.out.println("Total: 1");
                return;
            }
            pendingResponses = childrenIds.size();
            subtreeCount = 0;
            for(String childrenId: childrenIds) sendMessage(childrenId, "COUNT_REQUEST");
        }
        if (message.startsWith("COUNT_RESPONSE:")) {
            String[] parts = message.split(":");
            String reqId = parts[1];
            int childCount = Integer.parseInt(parts[2]);

            if(!reqId.equals(this.requestId)) {
                System.out.println("  [" + id + "] ignoring stale response for: " + reqId);
                return;
            }

            subtreeCount += childCount;
            pendingResponses--;
            if(pendingResponses == 0) {
                int total = subtreeCount + 1;
                if(parentId == null)
                    System.out.println("Total: " + total);
                else
                    sendMessage(parentId, "COUNT_RESPONSE:" + total);
            }
        }
    }

    /**
     * Send a message to another node
     * (Assume this triggers receiveMessage on the target node)
     */
    public void sendMessage(String toNodeId, String message) {
        System.out.println("  [" + id + "] -> [" + toNodeId + "]: " + message);
        ClusterNodeDistributed target = nodeRegistry.get(toNodeId);
        if(target != null) {
            target.receiveMessage(this.id, message);
        }
    }


    public static void main(String[] args) {
        //       A
        //      / \
        //     B   C
        //    /
        //   D

        ClusterNodeDistributed a = new ClusterNodeDistributed("A");
        ClusterNodeDistributed b = new ClusterNodeDistributed("B");
        ClusterNodeDistributed c = new ClusterNodeDistributed("C");
        ClusterNodeDistributed d = new ClusterNodeDistributed("D");

        a.addChild("B");
        a.addChild("C");
        b.addChild("D");

        b.setParent("A");
        c.setParent("A");
        d.setParent("B");

        System.out.println("=== First Count (req-001) ===\n");
        a.receiveMessage(null, "COUNT_REQUEST:req-001");

        System.out.println("\n=== Duplicate Request (req-001) - Should be ignored ===\n");
        a.receiveMessage(null, "COUNT_REQUEST:req-001");

        System.out.println("\n=== New Request (req-002) - Should work ===\n");
        a.receiveMessage(null, "COUNT_REQUEST:req-002");
    }
}
