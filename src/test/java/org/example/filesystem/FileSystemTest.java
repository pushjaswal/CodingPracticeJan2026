package org.example.filesystem;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.example.openai.coding.filesystem.FileSystem;
import org.junit.jupiter.api.Test;

class FileSystemTest {

    @Test
    void testBasicMkdir() throws Exception {
        FileSystem fs = new FileSystem();
        fs.mkdir("a");
        fs.cd("a");
        assertEquals("/a", fs.currentPath());
    }

    @Test
    void testNestedMkdir() throws Exception {
        FileSystem fs = new FileSystem();
        // This is tricky: mkdir("/a/b") usually requires 'a' to exist first in simple FS.
        // Or user tried to implement recursive mkdir?
        fs.mkdir("a");
        fs.cd("a");
        fs.mkdir("b");
        fs.cd("b");
        assertEquals("/a/b", fs.currentPath());
    }

    @Test
    void testCdParent() throws Exception {
        FileSystem fs = new FileSystem();
        fs.mkdir("a");
        fs.cd("a");
        fs.cd("..");
        assertEquals("/", fs.currentPath());

        fs.cd(".."); // Should stay at root
        assertEquals("/", fs.currentPath());
    }

    @Test
    void testPathReversalBug() throws Exception {
        FileSystem fs = new FileSystem();
        fs.mkdir("abc");
        fs.cd("abc");
        // User's logic reverses the STRING "abc/" -> "/cba"
        // Expected: "/abc"
        assertEquals("/abc", fs.currentPath());
    }
}
