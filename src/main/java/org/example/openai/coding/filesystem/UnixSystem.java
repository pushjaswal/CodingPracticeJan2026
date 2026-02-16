package org.example.openai.coding.filesystem;

import java.util.*;

public class UnixSystem {

    private Map<String, String> symlinks;
    private Set<String> directories;
    private String currentDir;

    public UnixSystem(Map<String, String> symlinks, Set<String> directories) {
        this.symlinks = symlinks;
        this.directories = directories;
        this.currentDir = "/";
    }

    public String cd(String path) {
        // Convert to absolute
        String absolute = path.startsWith("/") ? path : currentDir + "/" + path;

        // Normalize with stack
        String normalized = normalize(absolute);

        // Resolve symlinks with cycle detection
        String resolved = resolveSymlinks(normalized);

        // Validate and update
        if (!directories.contains(resolved)) {
            return "Error: Invalid path";
        }
        currentDir = resolved;
        return currentDir;
    }

    private String normalize(String path) {
        Stack<String> stack = new Stack<>();

        for (String part : path.split("/")) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (part.equals("..")) {
                if (!stack.isEmpty()) stack.pop();
            } else {
                stack.push(part);
            }
        }

        return stack.isEmpty() ? "/" : "/" + String.join("/", stack);
    }

    private String resolveSymlinks(String path) {
        Set<String> visited = new HashSet<>();

        while (symlinks.containsKey(path)) {
            if (visited.contains(path)) {
                return "Error: Cycle detected";
            }
            visited.add(path);

            String target = symlinks.get(path);

            // Handle relative symlinks
            if (!target.startsWith("/")) {
                String parent = path.substring(0, Math.max(1, path.lastIndexOf('/')));
                target = parent + "/" + target;
            }

            path = normalize(target);
        }

        return path;
    }

    // Quick test
    public static void main(String[] args) {
        Map<String, String> symlinks = new HashMap<>();
        Set<String> dirs = new HashSet<>(Arrays.asList(
                "/", "/home", "/home/user", "/var", "/var/docs"
        ));

        symlinks.put("/home/user/link", "/var/docs");

        UnixSystem cd = new UnixSystem(symlinks, dirs);

        System.out.println(cd.cd("/home/user"));           // /home/user
        System.out.println(cd.cd("../.."));                 // /
        System.out.println(cd.cd("/home//user/./link"));   // /var/docs
    }
}
