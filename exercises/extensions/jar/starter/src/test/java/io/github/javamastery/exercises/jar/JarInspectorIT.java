package io.github.javamastery.exercises.jar;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete the inspector and launch the packaged JAR first")
class JarInspectorIT {
    @TempDir Path work;
    private Path tool;

    record Run(int exit, String out, String err) {}

    @BeforeEach
    void copyArtifact() throws IOException {
        tool = Files.copy(Path.of(System.getProperty("inspector.jar")), work.resolve("jar inspector.jar"));
    }

    private Run launch(String... args) throws IOException, InterruptedException {
        throw new UnsupportedOperationException("Launch the packaged inspector and capture both streams and exit status");
    }

    @Test
    void manifestLaunchesFromAnUnrelatedWorkingDirectory() throws Exception {
        var result = launch(tool.getFileName().toString());
        assertEquals(0, result.exit(), result.err());
        assertTrue(result.out().contains("Main-Class: io.github.javamastery.exercises.jar.JarInspector"));
        assertTrue(result.out().contains("Nested JARs: 0"));
        assertTrue(result.err().isBlank(), result.err());
    }

    @Test
    void reportsUsageAndReadErrorsOnStderr() throws Exception {
        var usage = launch();
        assertEquals(2, usage.exit(), usage.err());
        assertTrue(usage.out().isEmpty());
        assertTrue(usage.err().contains("Usage:"));
        var missing = launch("missing file.jar");
        assertEquals(1, missing.exit());
        assertTrue(missing.out().isEmpty());
        assertTrue(missing.err().contains("Cannot read archive:"));
    }

    @Test
    void checksThePackagedToolAsANestedDependency() throws Exception {
        var app = work.resolve("course app.jar");
        try (var jar = new JarOutputStream(Files.newOutputStream(app))) {
            jar.putNextEntry(new JarEntry("BOOT-INF/lib/tool.jar"));
            Files.copy(tool, jar);
            jar.closeEntry();
        }
        var supported = launch("--release", "21", "--boot-libs", app.toString());
        assertEquals(0, supported.exit(), supported.err());
        assertTrue(supported.out().lines().anyMatch(line -> line.matches("Checked: [1-9][0-9]*")));
        assertTrue(supported.out().contains("Incompatible: 0"));
        var old = launch("--release", "17", "--boot-libs", app.toString());
        assertEquals(3, old.exit(), old.err());
        assertTrue(old.out().contains("First mismatch: BOOT-INF/lib/tool.jar!/"));
        assertTrue(old.err().isBlank(), old.err());
    }
}
