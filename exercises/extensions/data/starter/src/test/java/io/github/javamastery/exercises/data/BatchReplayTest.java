package io.github.javamastery.exercises.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Implement daily aggregation, publication and batch replay first")
class BatchReplayTest {
    @TempDir Path directory;
    private static final String FIRST = "e1\tJAVA-CORE\t2026-01-01T10:00:00Z\t60";

    private Path input(String name, String rows) throws IOException {
        return Files.writeString(directory.resolve(name), EventImport.HEADER + "\n" + rows);
    }

    @Test
    void mergesAcrossFilesAndReplaysInEitherOrder() throws IOException {
        var a = input("first.tsv", FIRST + "\nbad");
        var b = input("late events.tsv", "e1\tJAVA-CORE\t2026-01-01T18:00:00+08:00\t60\n"
                + "e2\tJAVA-CORE\t2026-01-01T08:00:00Z\t15");
        var output = directory.resolve("report.tsv");
        var result = BatchReplay.run(ZoneOffset.UTC, output, List.of(a, b));
        assertEquals(1, result.duplicates());
        assertEquals(1, result.rejected());
        var expected = "day\tcourse_code\tevents\tminutes\n2026-01-01\tJAVA-CORE\t2\t75\n";
        assertEquals(expected, Files.readString(output));
        assertEquals(result, BatchReplay.run(ZoneOffset.UTC, output, List.of(b, a)));
        assertEquals(expected, Files.readString(output));
    }

    @Test
    void laterFailureNeverPublishesPartialResults() throws IOException {
        var first = input("first.tsv", FIRST);
        var old = Files.writeString(directory.resolve("report.tsv"), "previous");
        var conflict = input("conflict.tsv", FIRST + "0");
        assertThrows(IllegalArgumentException.class, () -> BatchReplay.run(ZoneOffset.UTC, old, List.of(first, conflict)));
        var invalid = Files.writeString(directory.resolve("invalid.tsv"), "wrong header");
        for (var other : List.of(invalid, directory.resolve("missing.tsv"))) {
            var failure = assertThrows(IOException.class, () -> BatchReplay.run(ZoneOffset.UTC, old, List.of(first, other)));
            assertTrue(failure.getMessage().contains(other.getFileName().toString()));
        }
        assertEquals("previous", Files.readString(old));
    }

    @Test
    void refusesToOverwriteAnInputEvenWhenSpelledDifferently() throws IOException {
        var source = input("events.tsv", FIRST);
        var alias = directory.resolve(".").resolve("events.tsv");
        assertThrows(IllegalArgumentException.class, () -> BatchReplay.run(ZoneOffset.UTC, alias, List.of(source)));
        assertEquals(EventImport.HEADER + "\n" + FIRST, Files.readString(source));
    }
}
