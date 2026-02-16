package org.example.waymo.trie;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Trie {

    class Node {
        char value;
        boolean isWord;
        Map<Character, Node> children;

        Node(char value) {
            this.value = value;
            children = new HashMap<>();
        }

        public void setIsWord(boolean isWord) {
            this.isWord = isWord;
        }
    }

    private final Node root;

    Trie() {
        root = new Node('/');
    }

    public void insert(String word) {
        char[] chars = word.toCharArray();
        Node curr = root;
        for(char c: chars) {
            if(curr.children.containsKey(c)) {
                curr = curr.children.get(c);
            } else {
                Node newNode = new Node(c);
                curr.children.put(c, newNode);
                curr = curr.children.get(c);
            }
        }
        curr.setIsWord(true);
    }

    public boolean search(String word) {
        char[] chars = word.toCharArray();
        Node curr = root;
        for (char c: chars) {
            if(!curr.children.containsKey(c)) return false;
            else curr = curr.children.get(c);
        }
        return curr.isWord;
    }

    public boolean searchWildCard(String word) {
        return search(word, 0, root);
    }

    private boolean search(String word, int i, Node node) {
        if(i == word.length()) return node.isWord;
        char curr = word.charAt(i);
        if (curr == '.') {
            for(char c: node.children.keySet()) {
                if(search(word, i + 1, node.children.get(c)))
                    return true;
            }
            return false;
        } else {
            if (!node.children.containsKey(word.charAt(i))) {
                return false;
            } else {
                return search(word, i + 1, node.children.get(curr));
            }
        }
    }

    public boolean startsWith(String prefix) {
        char[] chars = prefix.toCharArray();
        Node curr = root;

        for(char c: chars) {
            if(!curr.children.containsKey(c)) return false;
            curr = curr.children.get(c);
        }
        return true;
    }

    public static void main(String[] args) {
        Trie trie = new Trie();

        trie.insert("apple");
        System.out.println("search(apple): " + trie.search("apple"));     // true
        System.out.println("search(app): " + trie.search("app"));         // false
        System.out.println("startsWith(app): " + trie.startsWith("app")); // true

        trie.insert("app");
        System.out.println("search(app): " + trie.search("app"));         // true

        // Additional tests
        trie.insert("application");
        System.out.println("search(application): " + trie.search("application")); // true
        System.out.println("startsWith(appl): " + trie.startsWith("appl"));       // true
        System.out.println("search(appl): " + trie.search("appl"));

        System.out.println();
        System.out.println();
        System.out.println();


        trie.insert("bad");
        trie.insert("dad");
        trie.insert("mad");


        System.out.println("search(pad): " + trie.searchWildCard("pad"));   // false
        System.out.println("search(bad): " + trie.searchWildCard("bad"));   // true
        System.out.println("search(.ad): " + trie.searchWildCard(".ad"));   // true
        System.out.println("search(b..): " + trie.searchWildCard("b.."));   // true
        System.out.println("search(...): " + trie.searchWildCard("..."));   // true
        System.out.println("search(...d): " + trie.searchWildCard("...d")); // false

        // Additional test
        trie.insert("a");
        System.out.println("search(.): " + trie.searchWildCard("."));       // true
        System.out.println("search(a): " + trie.searchWildCard("a"));       // true
        System.out.println("search(.a): " + trie.searchWildCard(".a"));     // false
    }
}
