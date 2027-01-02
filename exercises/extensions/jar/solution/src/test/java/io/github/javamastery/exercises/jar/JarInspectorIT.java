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

class JarInspectorIT {
    @TempDir Path work;
    private Path tool;

    record Run(int exit, String out, String err) {}

    @BeforeEach
    void copyArtifact() throws IOException {
        tool = Files.copy(Path.of(System.getProperty("inspector.jar")), work.resolve("jar inspector.jar"));
    }

    private Run launch(String... args) throws IOException, InterruptedException {
        String java = System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows") ? "java.exe" : "java";
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", java).toString(),
                "-jar", tool.toString()));
        command.addAll(List.of(args));
        Path out = work.resolve("stdout.txt");
        Path err = work.resolve("stderr.txt");
        var process = new ProcessBuilder(command).directory(work.toFile())
                .redirectOutput(out.toFile()).redirectError(err.toFile()).start();
        try {
            assertTrue(process.waitFor(15, TimeUnit.SECONDS), "Inspector timed out: " + command);
            return new Run(process.exitValue(), Files.readString(out), Files.readString(err));
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
                assertTrue(process.waitFor(5, TimeUnit.SECONDS), "Inspector did not terminate");
            }
        }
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
    void packagedReactorModeFindsPairsAndPreservesLookupExitCodes() throws Exception {
        Path repo = work.resolve("external checkout");
        Path starter = repo.resolve("starter");
        Path solution = repo.resolve("solution");
        Files.createDirectories(starter);
        Files.createDirectories(solution);
        writePom(repo, "<artifactId>example</artifactId><modules><module>starter</module><module>solution</module></modules>");
        writePom(starter, "<artifactId>example-starter</artifactId>");
        writePom(solution, "<artifactId>example-solution</artifactId>");

        var pair = launch("--reactor", "--pair", repo.getFileName().toString(), "example");
        assertEquals(0, pair.exit(), pair.err());
        assertEquals(List.of("starter\t:example-starter\tstarter", "solution\t:example-solution\tsolution"),
                pair.out().lines().toList());
        assertEquals("", pair.err());

        var inventory = launch("--reactor", "--list-pairs", repo.getFileName().toString());
        assertEquals(0, inventory.exit(), inventory.err());
        assertEquals(List.of("topic\tstarterSelector\tsolutionSelector",
                ".\t:example-starter\t:example-solution"), inventory.out().lines().toList());

        var missing = launch("--reactor", repo.getFileName().toString(), "absent");
        assertEquals(3, missing.exit(), missing.err());
        assertEquals("", missing.out());
        assertTrue(missing.err().contains("No matching Maven modules"));

        var usage = launch("--reactor");
        assertEquals(2, usage.exit(), usage.err());
        assertTrue(usage.err().contains("java -jar jar-inspector.jar --reactor"));
    }

    private static void writePom(Path directory, String content) throws IOException {
        Files.writeString(directory.resolve("pom.xml"), """
                <project xmlns="http://maven.apache.org/POM/4.0.0">%s</project>
                """.formatted(content));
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
