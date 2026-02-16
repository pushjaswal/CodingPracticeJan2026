package org.example.lsm;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.example.openai.coding.lsm.CompactionService;
import org.junit.jupiter.api.Test;

class CompactionServiceTest {

    @Test
    void testCompact() throws IOException {
        // 1. Create two small sorted files
        File f1 = createTempFile("f1.sst", "k1,v1\nk3,v3\n");
        File f2 = createTempFile("f2.sst", "k2,v2\nk4,v4\n");
        File out = new File("compacted.sst");

        try {
            // 2. Run Compaction
            CompactionService service = new CompactionService();
            service.compact(List.of(f1.getAbsolutePath(), f2.getAbsolutePath()), out.getAbsolutePath());

            // 3. Verify Output
            List<String> lines = Files.readAllLines(out.toPath());
            assertEquals(4, lines.size());
            assertEquals("k1,v1", lines.get(0));
            assertEquals("k2,v2", lines.get(1));
            assertEquals("k3,v3", lines.get(2));
            assertEquals("k4,v4", lines.get(3));

        } finally {
            // Cleanup
            f1.delete();
            f2.delete();
            out.delete();
        }
    }

    private File createTempFile(String name, String content) throws IOException {
        File f = new File(name);
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(f))) {
            bw.write(content);
        }
        return f;
    }
}
