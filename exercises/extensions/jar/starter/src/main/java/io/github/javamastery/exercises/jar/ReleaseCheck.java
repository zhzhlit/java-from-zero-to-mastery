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
        throw new UnsupportedOperationException("Check the application and direct BOOT-INF/lib dependencies");
    }

    static long copy(InputStream input, OutputStream output, long limit) throws IOException {
        throw new UnsupportedOperationException("Bound the actual bytes written");
    }

    static Result check(Path path, int release) throws IOException {
        throw new UnsupportedOperationException("Check the effective class headers for the target Java release");
    }
}
