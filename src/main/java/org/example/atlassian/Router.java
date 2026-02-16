package org.example.atlassian;

import java.util.HashMap;
import java.util.Map;

public class Router {

    class Node{
        Map<String, Node> children;
        String handler;

        Node() {
            children = new HashMap<>();
        }
    }

    private Node root;

    Router() {
        root = new Node();
    }

    public void addRoute(String path, String handler) {
        Node curr = root;
        for(String part: path.split("/")) {
            if(part.isEmpty()) continue;
            curr = curr.children.computeIfAbsent(part, k -> new Node());
        }
        curr.handler = handler;
    }

    public String call(String path) {
        Node curr = root;
        for(String part: path.split("/")) {
            if(part.isEmpty()) continue;
            Node next = curr.children.get(part);
            if (next == null) next = curr.children.get("*");
            if (next == null) {
                return null;
            }
            curr = next;
        }
        return curr.handler;
    }
}
