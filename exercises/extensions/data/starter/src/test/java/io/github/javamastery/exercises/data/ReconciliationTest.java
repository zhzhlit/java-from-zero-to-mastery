package io.github.javamastery.exercises.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete batch validation and reconciliation first")
class ReconciliationTest {
    @TempDir Path directory;
    private Path control;
    private Path output;
    private Path manifest;
    private static final String A = "2026-01-01\tA\t1\t15\n";
    private static final String B = "2026-01-01\tB\t1\t45\n";

    @BeforeEach
    void prepare() throws IOException {
        manifest = Files.writeString(directory.resolve("batch.tsv"), BatchManifest.HEADER + "\nevents.tsv\t2\t0\n");
        Files.writeString(directory.resolve("events.tsv"), EventImport.HEADER + "\n"
                + "a\tA\t2026-01-01T10:00Z\t15\nb\tB\t2026-01-01T10:00Z\t45\n");
        control = directory.resolve("control.tsv");
        output = Files.writeString(directory.resolve("daily.tsv"), "old");
    }

    private void run(String rows) throws IOException {
        Files.writeString(control, DailyLearning.HEADER + "\n" + rows);
        BatchManifest.run(ZoneOffset.UTC, output, manifest, control);
    }

    @Test
    void acceptsReorderedKeysAndPublishesSortedRows() throws IOException {
        run(B + A);
        assertEquals(DailyLearning.HEADER + "\n" + A + B, Files.readString(output));
    }

    @Test
    void rejectsOffsettingMinuteErrorsAndWrongCountsBeforePublishing() throws IOException {
        assertThrows(IOException.class, () -> run(A.replace("15", "16") + B.replace("45", "44")));
        assertThrows(IOException.class, () -> run(A.replace("\t1\t", "\t2\t") + B));
        assertEquals("old", Files.readString(output));
    }

    @Test
    void rejectsMissingExtraDuplicateAndMalformedRowsAndProtectsControlFile() throws IOException {
        for (var rows : new String[]{A, A + B + A, A + B + A.replace("A", "C"), A + "bad", A.replace("01-01", "02-30") + B}) {
            assertThrows(IOException.class, () -> run(rows));
        }
        assertEquals("old", Files.readString(output));
        Files.writeString(control, DailyLearning.HEADER + "\n" + B + A);
        assertThrows(IOException.class, () -> BatchManifest.run(ZoneOffset.UTC, control, manifest, control));
        assertEquals(DailyLearning.HEADER + "\n" + B + A, Files.readString(control));
    }
}
