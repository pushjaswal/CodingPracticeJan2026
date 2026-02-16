package org.example.filesystem;

import org.example.openai.coding.filesystem.FileSystemLeetCode588;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class FileSystemLeetCode588Test {

    @Test
    void testMkdirAndLs() {
        FileSystemLeetCode588 fs = new FileSystemLeetCode588();
        fs.mkdir("/a/b/c");

        List<String> listing = fs.ls("/a/b");
        assertEquals(List.of("c"), listing);

        // Test Sorting (TreeMap benefit)
        fs.mkdir("/a/b/a");
        fs.mkdir("/a/b/z");

        // Should be [a, c, z]
        assertEquals(List.of("a", "c", "z"), fs.ls("/a/b"));
    }

    @Test
    void testAddAndReadContent() {
        FileSystemLeetCode588 fs = new FileSystemLeetCode588();
        fs.addContentToFile("/a/b/c/d/hello.txt", "Hello");
        assertEquals("Hello", fs.readContentFromFile("/a/b/c/d/hello.txt"));

        // Append content
        fs.addContentToFile("/a/b/c/d/hello.txt", " World");
        assertEquals("Hello World", fs.readContentFromFile("/a/b/c/d/hello.txt"));
    }

    @Test
    void testFileLs() {
        FileSystemLeetCode588 fs = new FileSystemLeetCode588();
        fs.addContentToFile("/a/b/c/d/hello.txt", "Hello");

        // ls on a file should return [filename]
        List<String> listing = fs.ls("/a/b/c/d/hello.txt");
        assertEquals(List.of("hello.txt"), listing);
    }
}
