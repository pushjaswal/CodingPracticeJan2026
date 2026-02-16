package org.example.atlassian;

import java.util.*;

public class UnixPathResolver {

    // FileSystem State: Store Symlinks (Source -> Target)
    // Key: Absolute Path (e.g., "/home/link"), Value: Target Path (e.g., "/etc")
    private final Map<String, String> symlinks = new HashMap<>();

    public void addSymlink(String source, String target) {
        symlinks.put(source, target);
    }

    /**
     * Resolves a path to its canonical absolute form, handling: 1. Relative
     * components (., ..) 2. Symbolic Links 3. Cycle Detection
     */
    public String resolve(String startPath) {
        // We use a Set to detect cycles in Symlink resolution
        Set<String> visited = new HashSet<>();
        return resolveRecursive(startPath, visited);
    }

    private String resolveRecursive(String path, Set<String> visited) {
        // 1. Basic simplification (Handle ".", "..", "//")
        // This gives us a clean "logical" path to process
        String simplified = simplifyPath(path);

        // 2. Check if this specific path has already been visited in this resolution chain
        if (!visited.add(simplified)) {
            throw new RuntimeException("Cycle detected: " + simplified);
        }

        // 3. Process components to check for Symlinks
        // We must check from left to right: /a/b/c
        // 1. Check /a -> if symlink, resolve it, then append /b/c
        // 2. Check /a/b -> ...
        String[] parts = simplified.split("/");
        StringBuilder currentPath = new StringBuilder();

        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) {
                continue;
            }

            currentPath.append("/").append(parts[i]);
            String currentAbsPath = currentPath.toString();

            // If we hit a symlink, we must resolve IT, then append the rest
            if (symlinks.containsKey(currentAbsPath)) {
                String target = symlinks.get(currentAbsPath);

                // Construct the "Remaining" unrecognized path
                // e.g. path="/link/file", link->"/target". Remaining="/file"
                // New Path = "/target" + "/file"
                StringBuilder remaining = new StringBuilder();
                for (int j = i + 1; j < parts.length; j++) {
                    remaining.append("/").append(parts[j]);
                }

                String newPath = target + remaining.toString();

                // RECURSE: Resolve the new path (with updated visited set)
                return resolveRecursive(newPath, visited);
            }
        }

        // If no symlinks found, this is the canonical path
        return simplified;
    }

    // Standard Stack-Based Path Simplifier (LeetCode 71)
    private String simplifyPath(String path) {
        Deque<String> stack = new ArrayDeque<>();
        String[] components = path.split("/");

        for (String component : components) {
            if (component.equals(".") || component.isEmpty()) {
                continue;
            }
            if (component.equals("..")) {
                if (!stack.isEmpty()) {
                    stack.pop();
                }
            } else {
                stack.push(component);
            }
        }

        StringBuilder result = new StringBuilder();
        for (Iterator<String> it = stack.descendingIterator(); it.hasNext(); ) {
            String dir = it.next();
            result.append("/");
            result.append(dir);
        }

        return result.length() > 0 ? result.toString() : "/";
    }

    public static void main(String[] args) {
        UnixPathResolver fs = new UnixPathResolver();

        // 1. Basic Path
        System.out.println("Basic: " + fs.resolve("/a/b/../c/./d")); // -> /a/c/d

        // 2. Symlinks
        // /x -> /a/b
        fs.addSymlink("/x", "/a/b");
        System.out.println("Symlink: " + fs.resolve("/x/c")); // -> /a/b/c

        // 3. Multi-Level Symlink
        // /y -> /x  (which is /a/b)
        fs.addSymlink("/y", "/x");
        System.out.println("Multi-Link: " + fs.resolve("/y/d")); // -> /a/b/d

        // 4. Cycle Detection
        // /loop -> /loop
        fs.addSymlink("/loop", "/loop");
        try {
            System.out.println(fs.resolve("/loop"));
        } catch (RuntimeException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
