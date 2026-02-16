package org.example.openai.coding.day3_distributed;

import java.util.*;

import static org.example.openai.coding.day3_distributed.ConvergeCastPractice.Message.Type.INIT;
import static org.example.openai.coding.day3_distributed.ConvergeCastPractice.Message.Type.RESULT;
import static org.example.openai.coding.day3_distributed.ConvergeCastPractice.Network.send;

public class ConvergeCastPractice {

    static class Node {
        final int id;
        final List<Integer> neighbors = new ArrayList<>();

        Integer parentId = null;
        int expectedReplies = 0;
        int currentSum = 1;


        Node(int id) {
            this.id = id;
        }

        public void onMessage(Message message) {
            if(message.type.equals(INIT)) {
                parentId = message.from;
                for(Integer neighbor: neighbors) {
                    if(!Objects.equals(neighbor, parentId)) {
                        send(new Message(INIT, neighbor, id, currentSum));
                        expectedReplies++;
                    }
                }
                if (expectedReplies == 0) {
                    send(new Message(RESULT, parentId, id, currentSum));
                }
            } else if(message.type.equals(RESULT)) {
                currentSum += message.payload;
                expectedReplies--;
                if (expectedReplies == 0) {
                    send(new Message(RESULT, parentId, id, currentSum));
                }
            }
        }
    }

    static class Message  {
        enum Type {INIT, RESULT}
        Type type;
        int payload;
        int from;
        int to;

        Message(Type type, int to, int from, int payload) {
            this.type = type;
            this.payload = payload;
            this.from = from;
            this.to = to;
        }
    }

    static class Network {
        static Queue<Message> queue = new LinkedList<>();
        static void send(Message m) {queue.add(m);}
    }



    public static void main(String[] args) {
        // 1 -- (2, 3)
        // 2 -- (4, 5)
        Map<Integer, Node> nodes = new HashMap<>();
        for(int i=1; i<=5; i++) nodes.put(i, new Node(i));

        link(nodes, 1, 2); link(nodes, 1, 3);
        link(nodes, 2, 4); link(nodes, 2, 5);
        System.out.println("Starting Broadcast...");
        Network.send(new Message(INIT, 1, -1, 0)); // Start from Outside (-1) to Node 1

        long start = System.currentTimeMillis();
        while(System.currentTimeMillis() - start < 1000) {
            Message msg = Network.queue.poll();
            if(msg != null) {
                if(msg.to == -1) {
                    System.out.println("🎉 FINAL COUNT: " + msg.payload);
                    return;
                }
                if (nodes.containsKey(msg.to))
                    nodes.get(msg.to).onMessage(msg);
            }
        }
    }
    static void link(Map<Integer, Node> map, int a, int b) {
        map.get(a).neighbors.add(b);
        map.get(b).neighbors.add(a);
    }
}
