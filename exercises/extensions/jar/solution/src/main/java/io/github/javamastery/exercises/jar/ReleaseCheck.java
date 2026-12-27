package io.github.javamastery.exercises.jar;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.lang.reflect.ClassFileFormatVersion;
import java.nio.file.Path;
import java.util.jar.JarFile;

final class ReleaseCheck {
    record Result(int checked, int incompatible, String firstMismatch) {}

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
