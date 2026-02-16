package org.example.openai.coding.day4_practical;

import java.io.File;
import java.util.List;
import java.util.Stack;
import java.util.stream.Collectors;

/**
 * Day 4: Resumable File Search Task: Implement a File Crawler that can be
 * paused and resumed.
 * <p>
 * 1. `next()` returns the next file found (Iterative DFS). 2. `getState()`
 * returns a Serializable snapshot. 3. `Core Logic`: Use a Stack, do not use
 * Recursion.
 */
public class ResumableSearchPractice {



    static class Crawler {
        Stack<File> stack = new Stack<>();
        // TODO: What state do you need?

        public Crawler(File root) {
            stack.push(root);
        }

        // Constructor for Resuming
        public Crawler(List<String> savedState) {
            for(String state: savedState) {
                File file = new File(state);
                stack.push(file);
            }
        }

        public boolean hasNext() {
            while (!stack.isEmpty() && !stack.peek().isFile()) {
                if(stack.peek().isDirectory()) {
                    File[] files = stack.pop().listFiles();

                    if(files != null) {
                        for(File file: files) {
                            stack.push(file);
                        }
                    }
                }
            }
            return !stack.isEmpty() && stack.peek().isFile();
        }

        public File next() {
            // TODO: Return next file. If directory, expand it and continue.

            while (!stack.isEmpty() && !stack.peek().isFile()) {
                if(stack.peek().isDirectory()) {
                    File[] files = stack.pop().listFiles();
                    if(files != null) {
                        for(File file: files) {
                            stack.push(file);
                        }
                    }
                }
            }
            if(!stack.isEmpty() && stack.peek().isFile()) return stack.pop();
            return null;
        }

        public List<String> getState() {
            return stack.stream().map(File::getAbsolutePath).collect(Collectors.toList());
        }
    }

    // --- Harness (Don't modifiy unless needed) ---
    public static void main(String[] args) {
        // 1. Start Crawling
        System.out.println("--- SESSION 1 (Start) ---");
        Crawler crawler = new Crawler(new File("src")); // Scan our own source code

        for (int i = 0; i < 5 && crawler.hasNext(); i++) {
            System.out.println("Found: " + crawler.next());
        }

        // 2. Pause (Save State)
        System.out.println("--- PAUSING ---");
        List<String> savedState = crawler.getState();
        System.out.println("Saved State Stack: " + savedState);

        // 3. Resume (New Instance)
        System.out.println("--- SESSION 2 (Resume) ---");
        Crawler resumedCrawler = new Crawler(savedState);

        while (resumedCrawler.hasNext()) {
            System.out.println("Found: " + resumedCrawler.next());
        }
    }
}
