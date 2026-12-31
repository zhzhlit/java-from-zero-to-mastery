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
