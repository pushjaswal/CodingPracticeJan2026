package org.example.atlassian;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The "File Collection" Problem: 📂
 * Imagine a DropBox or Google Drive system.
 *         Input: Files have Name, Size, and optional CollectionName.
 *         File A (100mb) -> "Photos"
 * File B (200mb) -> "Photos"
 * File C (50mb) -> "Documents"
 * The Goal: "System, tell me which Collections are using the most space?"
 *         "Photos": 300mb
 * "Documents": 50mb
 * getTopK(1) -> returns ["Photos"].
 */

public class FileCollectionSystem {

    private long totalSize;
    private final Map<String, Long> collectionMap;

    FileCollectionSystem() {
        totalSize = 0;
        collectionMap = new HashMap<>();
    }

    public long getTotalSize() {
        return totalSize;
    }

    public void addFile(String file, long size, String collection) {
        totalSize += size;

        if(collection != null) {
            collectionMap.merge(collection, size, Long::sum);
        }
    }

    public void addFile(String file, long size, List<String> collections) {
        totalSize += size;

        if(collections != null) {
            for(String collection: collections) {
                collectionMap.merge(collection, size, Long::sum);
            }
        }
    }

    public List<String> getTopK(int k) {
        return collectionMap.entrySet().stream()
                .sorted((a,b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(k)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }
}
