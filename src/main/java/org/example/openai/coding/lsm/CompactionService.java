package org.example.openai.coding.lsm;

import java.io.*;
import java.util.*;

public class CompactionService {

    public record Entry (String key, String value, BufferedReader reader) {}

    public void compact(List<String> inputFiles, String outputFile) {

        List<BufferedReader> readers = new ArrayList<>();
        PriorityQueue<Entry> minHeap = new PriorityQueue<>(Comparator.comparing(e -> e.key));

        try {
            for(String file: inputFiles) {
                BufferedReader br = new BufferedReader(new FileReader(file));
                readers.add(br);
                String line = br.readLine();
                if(line != null) {
                    minHeap.add(parseLine(line, br));
                }
            }

            try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputFile))) {
                while (!minHeap.isEmpty()) {
                    Entry entry = minHeap.poll();
                    writer.write(entry.key + "," + entry.value);
                    writer.newLine();
                    String line = entry.reader.readLine();
                    if(line != null) {
                        minHeap.add(parseLine(line, entry.reader));
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            for(var r : readers) try {r.close();} catch (Exception e) {}
        }

    }

    private Entry parseLine(String line, BufferedReader br) {
        String[] parts = line.split(",");
        return new Entry(parts[0], parts[1], br);
    }
}
