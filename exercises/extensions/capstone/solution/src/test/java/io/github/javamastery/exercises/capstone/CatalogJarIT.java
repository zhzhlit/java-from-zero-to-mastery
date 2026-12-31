package io.github.javamastery.exercises.capstone;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class CatalogJarIT {
    @TempDir Path work;

    record Run(int exit, String stdout, String stderr) {}

    @Test
    void publishesNormalizedCatalogWithRelativePathsContainingSpaces() throws Exception {
        Files.writeString(work.resolve("input catalog.tsv"), " a \t Java \t30\r\nb\tSpring\t45\r\n");
        Path target = work.resolve("live catalog.tsv");
        Files.writeString(target, "old\tOld Course\t15\n");

        var result = launch("input catalog.tsv", "live catalog.tsv");

        assertEquals(0, result.exit(), result.stderr());
        assertEquals("Published courses: 2" + System.lineSeparator(), result.stdout());
        assertEquals("", result.stderr());
        assertEquals("a\tJava\t30\nb\tSpring\t45\n", Files.readString(target));
    }

    @Test
    void rejectsMalformedInputWithoutChangingThePublishedBytes() throws Exception {
        Files.writeString(work.resolve("input.tsv"), "a\tJava\t30\nbad row\n");
        byte[] previous = "old\tOld Course\t15\r\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        Path target = work.resolve("live.tsv");
        Files.write(target, previous);

        var result = launch("input.tsv", "live.tsv");

        assertEquals(3, result.exit(), result.stderr());
        assertEquals("", result.stdout());
        assertTrue(result.stderr().startsWith("Line 2: "), result.stderr());
        assertArrayEquals(previous, Files.readAllBytes(target));
    }

    @Test
    void checksThePackagedCatalogWithoutPublishing() throws Exception {
        Path input = work.resolve("input catalog.tsv");
        Path live = work.resolve("live.tsv");
        Files.writeString(input, "a\tJava\t30\n");
        Files.writeString(live, "old\tOld Course\t15\n");

        var result = launch("--check", "input catalog.tsv");

        assertEquals(0, result.exit(), result.stderr());
        assertEquals("Validated courses: 1" + System.lineSeparator(), result.stdout());
        assertEquals("", result.stderr());
        assertEquals("a\tJava\t30\n", Files.readString(input));
        assertEquals("old\tOld Course\t15\n", Files.readString(live));
    }

    @Test
    void reportsUsageWhenAnArgumentIsMissing() throws Exception {
        var result = launch("missing.tsv");

        assertEquals(2, result.exit(), result.stderr());
        assertEquals("", result.stdout());
        assertTrue(result.stderr().startsWith("Usage: "), result.stderr());
    }

    @Test
    void reportsMissingInputWithoutCreatingTheTarget() throws Exception {
        var result = launch("missing.tsv", "live.tsv");

        assertEquals(4, result.exit(), result.stderr());
        assertEquals("", result.stdout());
        assertTrue(result.stderr().startsWith("Catalog I/O failed: "), result.stderr());
        assertTrue(Files.notExists(work.resolve("live.tsv")));
    }

    @Test
    void restoresTheBytesOfAKnownGoodPublication() throws Exception {
        Path live = work.resolve("live.tsv");
        Path snapshot = work.resolve("approved version.tsv");
        Files.writeString(work.resolve("first.tsv"), " a \t Java \t30\r\nb\tSpring\t45\r\n");
        Files.writeString(work.resolve("next.tsv"), "a\tJava\t60\n");

        assertPublished("first.tsv", live, 2);
        byte[] approved = Files.readAllBytes(live);
        Files.copy(live, snapshot);

        assertPublished("next.tsv", live, 1);
        assertEquals("a\tJava\t60\n", Files.readString(live));

        var check = launch("--check", snapshot.getFileName().toString());
        assertEquals(0, check.exit(), check.stderr());
        assertEquals("Validated courses: 2" + System.lineSeparator(), check.stdout());
        assertEquals("a\tJava\t60\n", Files.readString(live));

        assertPublished(snapshot.getFileName().toString(), live, 2);
        assertArrayEquals(approved, Files.readAllBytes(live));
        assertArrayEquals(approved, Files.readAllBytes(snapshot));
    }

    @Test
    void rejectsADamagedSnapshotEvenIfTheCallerSkipsPreflight() throws Exception {
        Path live = work.resolve("live.tsv");
        Files.writeString(work.resolve("next.tsv"), "a\tJava\t60\n");
        Files.writeString(work.resolve("damaged.tsv"), "a\tJava\t30\nbroken row\n");
        assertPublished("next.tsv", live, 1);
        byte[] before = Files.readAllBytes(live);

        var check = launch("--check", "damaged.tsv");
        assertEquals(3, check.exit(), check.stderr());
        assertTrue(check.stderr().startsWith("Line 2: "), check.stderr());

        var rollback = launch("damaged.tsv", live.getFileName().toString());
        assertEquals(3, rollback.exit(), rollback.stderr());
        assertEquals("", rollback.stdout());
        assertTrue(rollback.stderr().startsWith("Line 2: "), rollback.stderr());
        assertArrayEquals(before, Files.readAllBytes(live));
    }

    private void assertPublished(String source, Path live, int count) throws Exception {
        var result = launch(source, live.getFileName().toString());
        assertEquals(0, result.exit(), result.stderr());
        assertEquals("Published courses: " + count + System.lineSeparator(), result.stdout());
        assertEquals("", result.stderr());
    }

    @Test
    void reportsTheDeliveredCatalogDiffWithoutChangingEitherFile() throws Exception {
        Path baseline = work.resolve("baseline catalog.tsv");
        Path candidate = work.resolve("candidate catalog.tsv");
        byte[] original = "a\tJava\t30\r\nb\tSQL\t45\r\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String proposed = "c\tGit\t20\na\tJava\t60\n";
        Files.write(baseline, original);
        Files.writeString(candidate, proposed);

        var result = launch("--diff", baseline.getFileName().toString(), candidate.getFileName().toString());

        assertEquals(0, result.exit(), result.stderr());
        assertEquals(List.of("Catalog diff: added=1 removed=1 updated=1",
                "Added: c", "Removed: b", "Updated: a"), result.stdout().lines().toList());
        assertEquals("", result.stderr());
        assertArrayEquals(original, Files.readAllBytes(baseline));
        assertEquals(proposed, Files.readString(candidate));
    }

    @Test
    void comparesAndPublishesUtf8WithBomWithoutChangingCatalogIdentity() throws Exception {
        Path baseline = Files.writeString(work.resolve("baseline.tsv"), "a\tJava\t30\n");
        Path input = Files.writeString(work.resolve("input.tsv"), "\uFEFFa\tJava\t30\r\n");
        Path live = work.resolve("live.tsv");

        var diff = launch("--diff", baseline.getFileName().toString(), input.getFileName().toString());
        assertEquals(0, diff.exit(), diff.stderr());
        assertEquals("Catalog diff: added=0 removed=0 updated=0", diff.stdout().strip());

        assertPublished(input.getFileName().toString(), live, 1);
        assertArrayEquals(Files.readAllBytes(baseline), Files.readAllBytes(live));
        assertEquals("\uFEFFa\tJava\t30\r\n", Files.readString(input));
    }

    @Test
    void rejectsMalformedUtf8BeforePublishing() throws Exception {
        Path live = Files.writeString(work.resolve("live.tsv"), "a\tJava\t30\n");
        Files.write(work.resolve("malformed.tsv"), new byte[] {(byte) 0xC3, 0x28});

        var result = launch("malformed.tsv", live.getFileName().toString());

        assertEquals(4, result.exit(), result.stderr());
        assertEquals("", result.stdout());
        assertTrue(result.stderr().startsWith("Catalog I/O failed:"), result.stderr());
        assertEquals("a\tJava\t30\n", Files.readString(live));
    }

    private Run launch(String... args) throws IOException, InterruptedException {
        String java = System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows")
                ? "java.exe" : "java";
        var command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", java).toString(),
                "-jar", System.getProperty("catalog.jar")));
        command.addAll(List.of(args));
        Path stdout = work.resolve("stdout.log");
        Path stderr = work.resolve("stderr.log");

        // Keep the streams separate without blocking the child on an unread pipe.
        var process = new ProcessBuilder(command).directory(work.toFile())
                .redirectOutput(stdout.toFile()).redirectError(stderr.toFile()).start();
        try {
            assertTrue(process.waitFor(15, TimeUnit.SECONDS), "Catalog JAR timed out");
            return new Run(process.exitValue(), Files.readString(stdout), Files.readString(stderr));
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
                assertTrue(process.waitFor(5, TimeUnit.SECONDS), "Catalog JAR did not stop");
            }
        }
    }
}
