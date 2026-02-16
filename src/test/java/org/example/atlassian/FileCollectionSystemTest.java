package org.example.atlassian;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileCollectionSystemTest {

    private FileCollectionSystem fileCollectionSystem;

    @BeforeEach
    void init() {
        fileCollectionSystem = new FileCollectionSystem();
    }

    @Test
    void testEmptySystem() {
        assertEquals(0,fileCollectionSystem.getTotalSize());
    }

    @Test
    void testAddFile() {
        fileCollectionSystem.addFile("file1.txt", 100, (String) null);
        assertEquals(100, fileCollectionSystem.getTotalSize());
    }

    @Test
    void testFileInMultipleCollection() {
        fileCollectionSystem.addFile("file1.txt", 100, List.of("col1", "col2"));
        assertEquals(100, fileCollectionSystem.getTotalSize());
        List<String> top2 = fileCollectionSystem.getTopK(2);
        assertTrue(top2.contains("col1"));
        assertTrue(top2.contains("col2"));
    }

    @Test
    void testCollectionSize() {
        fileCollectionSystem.addFile("file1.txt", 100, "col1");
        fileCollectionSystem.addFile("file2.txt", 200, "col1");
        fileCollectionSystem.addFile("file2.txt", 150, "col2");
        assertEquals("col1", fileCollectionSystem.getTopK(1).getFirst());
    }

}
