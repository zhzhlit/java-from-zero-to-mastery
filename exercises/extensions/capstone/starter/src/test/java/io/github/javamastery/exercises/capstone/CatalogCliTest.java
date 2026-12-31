package io.github.javamastery.exercises.capstone;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete CatalogCli after import and publication")
class CatalogCliTest {
    @TempDir
    Path directory;

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    @Test
    void reportsSuccessOnStdout() throws IOException {
        var input = Files.writeString(directory.resolve("course input.tsv"), "a\tJava\t20\n");
        var target = directory.resolve("live.tsv");
        assertEquals(0, run(input.toString(), target.toString()));
        assertEquals("Published courses: 1", out.toString(UTF_8).strip());
        assertEquals("", err.toString(UTF_8));
        assertEquals("a\tJava\t20\n", Files.readString(target));
    }

    @Test
    void rejectsBadArgumentsBeforeDoingAnyIo() {
        assertEquals(2, run("missing.tsv"));
        assertEquals(2, run(" ", "output.tsv"));
        assertEquals(2, run("invalid\0path", "output.tsv"));
        assertTrue(err.toString(UTF_8).startsWith("Usage:"));
        assertTrue(err.toString(UTF_8).contains("Invalid input or output path"));
        assertEquals("", out.toString(UTF_8));
    }

    @Test
    void reportsInvalidRowsAndEmptyCatalogsWithoutTouchingTheOutput() throws IOException {
        var input = Files.writeString(directory.resolve("input.tsv"), "a\tJava\t20\ninvalid\n");
        var target = Files.writeString(directory.resolve("live.tsv"), "old\tOld\t1\n");
        assertEquals(3, run(input.toString(), target.toString()));
        Files.writeString(input, "");
        assertEquals(3, run(input.toString(), target.toString()));

        assertTrue(err.toString(UTF_8).contains("Line 2:"));
        assertTrue(err.toString(UTF_8).contains("Catalog is empty"));
        assertEquals("", out.toString(UTF_8));
        assertEquals("old\tOld\t1\n", Files.readString(target));
    }

    @Test
    void distinguishesFileErrorsFromDataRejection() {
        var target = directory.resolve("live.tsv");
        assertEquals(4, run(directory.resolve("missing.tsv").toString(), target.toString()));
        assertTrue(err.toString(UTF_8).startsWith("Catalog I/O failed:"));
        assertEquals("", out.toString(UTF_8));
        assertFalse(Files.exists(target));
    }

    @Test
    void checksPublishableRowsWithoutWritingFiles() throws IOException {
        var input = Files.writeString(directory.resolve("course input.tsv"), "a\tJava\t20\n");
        var live = Files.writeString(directory.resolve("live.tsv"), "old\tOld\t1\n");

        assertEquals(0, run("--check", input.toString()));
        assertEquals("Validated courses: 1", out.toString(UTF_8).strip());
        assertEquals("", err.toString(UTF_8));
        assertEquals("a\tJava\t20\n", Files.readString(input));
        assertEquals("old\tOld\t1\n", Files.readString(live));
        try (var files = Files.list(directory)) {
            assertEquals(2, files.count());
        }
    }

    @Test
    void rejectsEmptyAndMalformedCatalogsDuringCheck() throws IOException {
        var input = Files.writeString(directory.resolve("input.tsv"), "a\tJava\t20\ninvalid\n");
        assertEquals(3, run("--check", input.toString()));
        Files.writeString(input, "");
        assertEquals(3, run("--check", input.toString()));

        assertTrue(err.toString(UTF_8).contains("Line 2:"));
        assertTrue(err.toString(UTF_8).contains("Catalog is empty"));
        assertEquals("", out.toString(UTF_8));
    }

    @Test
    void distinguishesCheckUsageFromMissingInput() {
        assertEquals(2, run("--check"));
        assertEquals(2, run("--check", "missing.tsv", "live.tsv"));
        assertEquals(2, run("--check", " "));
        assertEquals(2, run("--check", "invalid\0path"));
        assertEquals(4, run("--check", directory.resolve("missing.tsv").toString()));

        assertTrue(err.toString(UTF_8).contains("--check <input.tsv>"));
        assertTrue(err.toString(UTF_8).contains("Catalog I/O failed:"));
        assertEquals("", out.toString(UTF_8));
    }

    @Test
    void diffRejectsBadInputsWithoutReportingPartialChanges() throws IOException {
        var baseline = Files.writeString(directory.resolve("baseline.tsv"), "a\tJava\t20\n");
        var candidate = Files.writeString(directory.resolve("candidate.tsv"), "a\tJava\t30\nbroken\n");
        assertEquals(3, run("--diff", baseline.toString(), candidate.toString()));
        assertTrue(err.toString(UTF_8).contains("Invalid candidate catalog:"));
        assertTrue(err.toString(UTF_8).contains("Line 2:"));

        Files.writeString(baseline, "");
        assertEquals(3, run("--diff", baseline.toString(), candidate.toString()));
        assertTrue(err.toString(UTF_8).contains("Invalid baseline catalog:"));
        assertEquals("", out.toString(UTF_8));
    }

    @Test
    void diffDistinguishesBadArgumentsFromMissingFiles() {
        assertEquals(2, run("--diff", "baseline.tsv"));
        assertEquals(2, run("--diff", "baseline.tsv", "invalid\0path"));
        assertEquals(4, run("--diff", directory.resolve("missing.tsv").toString(), "candidate.tsv"));
        assertTrue(err.toString(UTF_8).contains("--diff <baseline.tsv> <candidate.tsv>"));
        assertTrue(err.toString(UTF_8).contains("Catalog I/O failed:"));
        assertEquals("", out.toString(UTF_8));
    }

    private int run(String... args) {
        return CatalogCli.run(args, new PrintStream(out, false, UTF_8), new PrintStream(err, false, UTF_8));
    }
}
