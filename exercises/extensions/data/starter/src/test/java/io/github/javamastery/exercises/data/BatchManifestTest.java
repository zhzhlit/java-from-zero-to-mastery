package io.github.javamastery.exercises.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Implement manifest validation and batch replay first")
class BatchManifestTest {
    @TempDir Path dir;
    private Path output;
    private Path manifest;

    @BeforeEach
    void prepare() throws IOException {
        output = Files.writeString(dir.resolve("daily.tsv"), "previous");
        manifest = dir.resolve("batch.tsv");
        String data = EventImport.HEADER + "\ne1\tA\t2026-01-01T10:00:00Z\t5\n";
        Files.writeString(dir.resolve("events.tsv"), data + "bad\n");
        Files.writeString(dir.resolve("late.tsv"), data);
    }

    private DailyLearning.Report run(String rows) throws IOException {
        Files.writeString(manifest, BatchManifest.HEADER + "\n" + rows);
        return BatchManifest.run(ZoneOffset.UTC, output, manifest);
    }

    @Test
    void checksPhysicalRowsBeforeDeduplicatingForTheReport() throws IOException {
        var report = run("events.tsv\t2\t1\nlate.tsv\t1\t0");
        assertEquals(1, report.duplicates());
        assertEquals(1, report.rejected());
        assertTrue(Files.readString(output).endsWith("2026-01-01\tA\t1\t5\n"));
    }

    @Test
    void rejectsMissingFilesWrongCountsAndExcessBadRowsBeforePublishing() throws IOException {
        for (var row : new String[]{"missing.tsv\t1\t0", "events.tsv\t3\t1", "events.tsv\t1\t0",
                "events.tsv\t2\t0", "late.tsv\t1\t0"}) {
            assertThrows(IOException.class, () -> run("late.tsv\t1\t0\n" + row));
            assertEquals("previous", Files.readString(output));
        }
    }

    @Test
    void refusesMalformedRulesAndManifestOverwrite() throws IOException {
        for (var invalid : new String[]{"", "../late.tsv\t1\t0", "late.tsv\t1\t1", "late.tsv\t1\t",
                "late.tsv\t999999999999\t0", "batch.tsv\t1\t0"}) {
            assertThrows(IOException.class, () -> run(invalid));
        }
        Files.writeString(manifest, BatchManifest.HEADER + "\nlate.tsv\t1\t0");
        assertThrows(IOException.class, () -> BatchManifest.run(ZoneOffset.UTC, manifest, manifest));
        assertEquals("previous", Files.readString(output));
    }
}
