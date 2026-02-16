package org.example.openai.coding.filesystem;

import java.security.spec.InvalidParameterSpecException;
import java.util.*;

public class FileSystem {

    static class Dir {
        String name;
        Map<String, Dir> subDirs;
        Dir parent;

        Dir(String name, Dir parent) {
            this.subDirs = new HashMap<>();
            this.name = name;
            this.parent = parent;
        }
    }

    private final Dir root;
    private Dir current;

    public FileSystem() {
        this.root = new Dir("/", null);
        this.current = root;
    }

    public void mkdir(String path) throws InvalidParameterSpecException {
        if(!current.subDirs.containsKey(path)) {
            current.subDirs.put(path, new Dir(path, current));
        }
    }

    public void cd(String path) throws InvalidParameterSpecException {
        if(path.charAt(0) == '/') {
            current = root;
        }
        String[] dirs = path.split("/");
        for(String dir: dirs) {
            if (dir.isEmpty() || dir.equals(".")) continue;
            if (dir.equals("..")) {
                if (current.parent != null) current = current.parent;
            }
            else current = current.subDirs.get(dir);
            if(current == null) throw new InvalidParameterSpecException("Not a valid path");
        }
    }

    public String currentPath() {
        if(current == root) return "/";
        Dir temp = current;

        Deque<String> stack = new ArrayDeque<>();
        while(temp != root) {
            stack.push(temp.name);
            temp = temp.parent;
        }
        return "/" + String.join("/", stack);
    }
}
