package org.example.openai.coding.filesystem;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

public class FileSystemLeetCode588 {

    private static class Node {
        boolean isFile;
        StringBuilder content = new StringBuilder();
        String name;
        TreeMap<String, Node> children = new TreeMap<>();

        Node(String name) {
            this.name = name;
        }
    }

    private final Node root;

    public FileSystemLeetCode588() {
        root = new Node("/");
    }

    public void mkdir(String path) {
        navigatePath(path);
    }

    public List<String> ls(String path) {
        Node node = root;
        String[] parts = path.split("/");

        for (String part: parts) {
            if(part.isEmpty()) continue;
            if(!node.children.containsKey(part)) return new ArrayList<>();
            node = node.children.get(part);
        }

        if(node.isFile) {
            List<String> list = new ArrayList<>();
            list.add(node.name);
            return list;
        }

        return new ArrayList<>(node.children.keySet());
    }

    public void addContentToFile(String filePath, String content) {
        Node node = navigatePath(filePath);
        node.isFile = true;
        node.content.append(content);
    }

    public String readContentFromFile(String filePath) {
        Node node = root;
        String[] parts = filePath.split("/");
        for (String part : parts) {
            if (part.isEmpty()) continue;
            node = node.children.get(part); // Assume path exists per constraints
        }
        return node.content.toString();
    }


    private Node navigatePath(String path) {
        Node node = root;
        String[] parts = path.split("/");
        for(String part: parts) {
            if (part.isEmpty()) continue;
            node.children.computeIfAbsent(part, k -> new Node(part));
            node = node.children.get(part);
        }
        return node;
    }
}
