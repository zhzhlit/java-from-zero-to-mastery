package io.github.javamastery.exercises.jar;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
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

@org.junit.jupiter.api.Disabled("Implement ReleaseCheck.check first")
class ReleaseCheckTest {
    @TempDir Path directory;

    private Path archive(boolean multiRelease, int minor, int major) throws IOException {
        var path = directory.resolve("app.jar");
        var manifest = new Manifest();
        manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        if (multiRelease) manifest.getMainAttributes().putValue("Multi-Release", "true");
        try (var jar = new JarOutputStream(Files.newOutputStream(path), manifest)) {
            header(jar, "App.class", 0, 52);
            header(jar, "META-INF/versions/17/App.class", minor, major);
            header(jar, "META-INF/versions/21/App.class", 0, 65);
        }
        return path;
    }

    private void header(JarOutputStream jar, String name, int minor, int major) throws IOException {
        jar.putNextEntry(new JarEntry(name));
        var data = new DataOutputStream(jar);
        data.writeInt(0xCAFEBABE);
        data.writeShort(minor);
        data.writeShort(major);
        jar.closeEntry();
    }

    @Test
    void checksOneVariantAndIdentifiesItsPhysicalPath() throws IOException {
        var path = archive(true, 0, 65);
        var ok = new ReleaseCheck.Result(1, 0, null);
        assertEquals(ok, ReleaseCheck.check(path, 8));
        assertEquals(new ReleaseCheck.Result(1, 1, "META-INF/versions/17/App.class (65.0)"),
                ReleaseCheck.check(path, 17));
        assertEquals(ok, ReleaseCheck.check(path, 21));
        assertEquals(ok, ReleaseCheck.check(archive(false, 0, 65), 17));
    }

    @Test
    void rejectsPreviewAndInvalidMinorVersions() throws IOException {
        assertEquals(1, ReleaseCheck.check(archive(true, 65535, 61), 17).incompatible());
        var broken = archive(true, 1, 61);
        assertThrows(IOException.class, () -> ReleaseCheck.check(broken, 17));
    }

    @Test
    void separatesMismatchUsageAndReadFailures() throws IOException {
        var output = new ByteArrayOutputStream();
        var out = new PrintStream(output);
        var err = new PrintStream(new ByteArrayOutputStream());
        var file = archive(true, 0, 65).toString();
        assertEquals(3, JarInspector.run(new String[]{"--release", "17", file}, out, err));
        assertTrue(output.toString().contains("META-INF/versions/17/App.class"));
        assertEquals(0, JarInspector.run(new String[]{"--release", "21", file}, out, err));
        for (String invalid : new String[]{"7", "22", "latest", "17.0"}) {
            assertEquals(2, JarInspector.run(new String[]{"--release", invalid, file}, out, err));
        }
        assertEquals(2, JarInspector.run(new String[]{"--release"}, out, err));
        for (byte[] bytes : new byte[][] {{1}, {0, 0, 0, 0}}) {
            try (var jar = new JarOutputStream(Files.newOutputStream(Path.of(file)))) {
                jar.putNextEntry(new JarEntry("Broken.class"));
                jar.write(bytes);
            }
            assertEquals(1, JarInspector.run(new String[]{"--release", "21", file}, out, err));
        }
    }
}
