package io.github.javamastery.exercises.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete event ingestion, daily aggregation and publication first")
class ReportPublicationTest {
    private static final String EVENT = "e1\tJAVA-CORE\t2026-01-01T10:00:00Z\t60";
    @TempDir Path directory;

    private void publish(Path target, String rows) throws IOException {
        var input = new BufferedReader(new StringReader(EventImport.HEADER + "\n" + rows));
        DailyLearning.publish(DailyLearning.summarize(input, ZoneOffset.UTC), target);
    }

    private void assertOnly(Path target) throws IOException {
        try (var paths = Files.list(directory)) {
            assertEquals(List.of(target), paths.toList());
        }
    }

    @Test
    void replacesThePreviousSnapshotAndReplayingDoesNotAppend() throws IOException {
        var target = Files.writeString(directory.resolve("daily report.tsv"), "old");
        publish(target, "bad\n" + EVENT);
        publish(target, EVENT + "\n" + EVENT);
        assertEquals(List.of("day\tcourse_code\tevents\tminutes", "2026-01-01\tJAVA-CORE\t1\t60"),
                Files.readAllLines(target));
        assertOnly(target);
    }

    @Test
    void emptyInvalidAndConflictingBatchesPreserveThePreviousReport() throws IOException {
        var target = Files.writeString(directory.resolve("daily.tsv"), "old");
        assertThrows(IOException.class, () -> publish(target, ""));
        assertThrows(IOException.class, () -> publish(target, "bad"));
        assertThrows(IllegalArgumentException.class, () -> publish(target, EVENT + "\n" + EVENT + "0"));
        assertEquals("old", Files.readString(target));
        assertOnly(target);
    }

    @Test
    void removesTheTemporaryFileWhenTheMoveFails() throws IOException {
        var target = Files.createDirectory(directory.resolve("occupied"));
        Files.writeString(target.resolve("existing"), "keep");
        assertThrows(IOException.class, () -> publish(target, EVENT));
        assertEquals("keep", Files.readString(target.resolve("existing")));
        assertOnly(target);
    }
}
