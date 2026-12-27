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
        throw new UnsupportedOperationException("Check the effective class headers for the target Java release");
    }
}
