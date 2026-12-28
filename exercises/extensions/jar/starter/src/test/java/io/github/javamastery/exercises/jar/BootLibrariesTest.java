package io.github.javamastery.exercises.jar;

import java.io.ByteArrayInputStream;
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

@org.junit.jupiter.api.Disabled("Implement boot dependency checks and bounded copying first")
class BootLibrariesTest {
    @TempDir Path directory;

    private void entry(JarOutputStream jar, String name, byte[] data) throws IOException {
        jar.putNextEntry(new JarEntry(name));
        jar.write(data);
        jar.closeEntry();
    }

    private Path application(String name, byte[] dependency) throws IOException {
        var path = directory.resolve("application.jar");
        try (var jar = new JarOutputStream(Files.newOutputStream(path))) {
            entry(jar, "BOOT-INF/classes/App.class", header(61));
            entry(jar, name, dependency);
            entry(jar, "BOOT-INF/lib/other/ignored.jar", new byte[0]);
            entry(jar, "assets/ignored.jar", new byte[0]);
        }
        return path;
    }

    private byte[] header(int major) {
        return new byte[] {(byte) 0xca, (byte) 0xfe, (byte) 0xba, (byte) 0xbe, 0, 0, 0, (byte) major};
    }

    @Test
    void checksEffectiveDependencyClassesOnlyWhenRequested() throws IOException {
        var bytes = new ByteArrayOutputStream();
        var manifest = new Manifest();
        manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        manifest.getMainAttributes().putValue("Multi-Release", "true");
        try (var jar = new JarOutputStream(bytes, manifest)) {
            entry(jar, "Lib.class", header(65));
            entry(jar, "META-INF/versions/21/Lib.class", header(65));
            entry(jar, "BOOT-INF/lib/not-recursive.jar", new byte[0]);
        }
        var app = application("BOOT-INF/lib/example.jar", bytes.toByteArray());
        assertEquals(new ReleaseCheck.Result(1, 0, null), ReleaseCheck.check(app, 17));
        assertEquals(new ReleaseCheck.Result(2, 1, "BOOT-INF/lib/example.jar!/Lib.class (65.0)"),
                ReleaseCheck.checkBoot(app, 17));
        assertEquals(new ReleaseCheck.Result(2, 0, null), ReleaseCheck.checkBoot(app, 21));
        var out = new PrintStream(new ByteArrayOutputStream());
        assertEquals(3, JarInspector.run(new String[]{"--release", "17", "--boot-libs", app.toString()}, out, out));
        assertEquals(2, JarInspector.run(new String[]{"--release", "17", "--boot-libs"}, out, out));
    }

    @Test
    void missingOrBrokenLibrariesFailInsteadOfReportingSuccess() throws IOException {
        var app = application("BOOT-INF/lib/broken.jar", new byte[0]);
        var error = assertThrows(IOException.class, () -> ReleaseCheck.checkBoot(app, 21));
        assertTrue(error.getMessage().contains("BOOT-INF/lib/broken.jar"));
        application("assets/readme", new byte[0]);
        assertThrows(IOException.class, () -> ReleaseCheck.checkBoot(app, 21));
    }

    @Test
    void enforcesTheActualCopyBudget() throws IOException {
        var output = new ByteArrayOutputStream();
        assertEquals(4, ReleaseCheck.copy(new ByteArrayInputStream(new byte[4]), output, 4));
        assertThrows(IOException.class, () -> ReleaseCheck.copy(new ByteArrayInputStream(new byte[5]), output, 4));
        assertEquals(4, output.size());
    }
}
