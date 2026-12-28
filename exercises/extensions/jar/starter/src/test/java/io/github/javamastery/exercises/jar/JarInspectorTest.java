package io.github.javamastery.exercises.jar;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Implement JarInspector.inspect first")
class JarInspectorTest {
    @TempDir Path directory;
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errors = new ByteArrayOutputStream();

    private int run(String... args) {
        return JarInspector.run(args, new PrintStream(output), new PrintStream(errors));
    }

    @Test
    void separatesLauncherFromApplicationWithoutLoadingClasses() throws IOException {
        var archive = directory.resolve("course app.jar");
        var manifest = new Manifest();
        var attributes = manifest.getMainAttributes();
        attributes.putValue("Manifest-Version", "1.0");
        attributes.putValue("Main-Class", "example.Launcher");
        attributes.putValue("Start-Class", "example.Application");
        try (var jar = new JarOutputStream(Files.newOutputStream(archive), manifest)) {
            for (String name : new String[] {"example/Launcher.class", "BOOT-INF/classes/example/Application.class",
                    "BOOT-INF/lib/library.jar", "README", "empty.jar/", "notes.class.txt"}) {
                jar.putNextEntry(new JarEntry(name));
                jar.closeEntry();
            }
        }
        assertEquals(new JarInspector.Report("example.Launcher", "example.Application", 2, 1),
                JarInspector.inspect(archive));
        assertEquals(0, run(archive.toString()));
        assertTrue(output.toString().contains("Main-Class: example.Launcher"));
        assertEquals(0, errors.size());
    }

    @Test
    void archiveWithoutManifestIsStillReadable() throws IOException {
        var archive = directory.resolve("library.jar");
        try (var jar = new JarOutputStream(Files.newOutputStream(archive))) {
            jar.putNextEntry(new JarEntry("util/Helper.class"));
        }
        assertEquals(new JarInspector.Report(null, null, 1, 0), JarInspector.inspect(archive));
        assertEquals(0, run(archive.toString()));
        assertTrue(output.toString().contains("Start-Class: -"));
    }

    @Test
    void distinguishesUsageErrorsFromUnreadableArchives() throws IOException {
        assertEquals(2, run());
        assertEquals(2, run(" "));
        assertEquals(2, run("a", "b"));
        assertEquals(1, run(directory.resolve("missing.jar").toString()));
        var invalid = Files.writeString(directory.resolve("invalid.jar"), "not an archive");
        assertEquals(1, run(invalid.toString()));
        assertEquals(0, output.size());
        assertTrue(errors.toString().contains("Cannot read archive"));
    }
}
