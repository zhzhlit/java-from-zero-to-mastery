package io.github.javamastery.exercises.jar;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.ClassFileFormatVersion;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarFile;

final class ReleaseCheck {
    record Result(int checked, int incompatible, String firstMismatch) {}

    static Result checkBoot(Path path, int release) throws IOException {
        var outer = check(path, release);
        int checked = outer.checked();
        int incompatible = outer.incompatible();
        String firstMismatch = outer.firstMismatch();
        long remaining = 256L * 1024 * 1024;
        int libraries = 0;
        try (var jar = new JarFile(path.toFile())) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory() || !name.matches("BOOT-INF/lib/[^/]+\\.jar")) continue;
                libraries++;
                // Never use an archive entry name as a filesystem path.
                Path temp = Files.createTempFile("boot-lib-", ".jar");
                try {
                    try (var input = jar.getInputStream(entry); var output = Files.newOutputStream(temp)) {
                        remaining -= copy(input, output, Math.min(remaining, 64L * 1024 * 1024));
                    }
                    var dependency = check(temp, release);
                    checked += dependency.checked();
                    incompatible += dependency.incompatible();
                    if (firstMismatch == null && dependency.firstMismatch() != null) {
                        firstMismatch = name + "!/" + dependency.firstMismatch();
                    }
                } catch (IOException failure) {
                    throw new IOException(name + ": " + failure.getMessage(), failure);
                } finally {
                    Files.deleteIfExists(temp);
                }
            }
        }
        if (libraries == 0) throw new IOException("No direct JARs in BOOT-INF/lib/");
        return new Result(checked, incompatible, firstMismatch);
    }

    static long copy(InputStream input, OutputStream output, long limit) throws IOException {
        byte[] buffer = new byte[8192];
        long total = 0;
        for (int n; (n = input.read(buffer)) != -1;) {
            total += n;
            if (total > limit) throw new IOException("Dependency byte limit exceeded");
            output.write(buffer, 0, n);
        }
        return total;
    }

    static Result check(Path path, int release) throws IOException {
        var target = Runtime.Version.parse(Integer.toString(release));
        int maxMajor = ClassFileFormatVersion.valueOf(target).major();
        int checked = 0;
        int incompatible = 0;
        String firstMismatch = null;
        try (var jar = new JarFile(path.toFile(), true, JarFile.OPEN_READ, target)) {
            var entries = jar.versionedStream().iterator();
            while (entries.hasNext()) {
                var entry = entries.next();
                // Without Multi-Release: true, versionedStream also lists inactive variants.
                if (entry.isDirectory() || !entry.getName().endsWith(".class")
                        || entry.getName().startsWith("META-INF/versions/")) continue;
                try (var input = new DataInputStream(jar.getInputStream(entry))) {
                    if (input.readInt() != 0xCAFEBABE) throw new IOException("Bad magic: " + entry.getRealName());
                    int minor = input.readUnsignedShort();
                    int major = input.readUnsignedShort();
                    if (major < 45 || (major >= 56 && minor != 0 && minor != 65535)) {
                        throw new IOException("Bad class version: " + entry.getRealName());
                    }
                    checked++;
                    if (major > maxMajor || (major >= 56 && minor == 65535)) {
                        incompatible++;
                        if (firstMismatch == null) firstMismatch = entry.getRealName() + " (" + major + "." + minor + ")";
                    }
                } catch (EOFException truncated) {
                    throw new IOException("Truncated class header: " + entry.getRealName(), truncated);
                }
            }
        }
        return new Result(checked, incompatible, firstMismatch);
    }
}
