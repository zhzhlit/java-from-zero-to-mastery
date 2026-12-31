package io.github.javamastery.exercises.capstone;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class CatalogImport {
    public record Course(String id, String title, int minutes) {}
    public record Issue(long line, String reason) {}
    public record Preview(List<Course> courses, List<Issue> issues) {
        public Preview {
            issues = List.copyOf(issues);
            courses = issues.isEmpty() ? List.copyOf(courses) : List.of();
        }
    }

    private CatalogImport() {}

    // The file adapter owns the reader for both publication and read-only checking.
    static Preview inspectFile(Path source) throws IOException {
        try (var reader = Files.newBufferedReader(source)) {
            return inspect(reader);
        }
    }

    // The caller owns the reader; I/O failures are not row validation errors.
    public static Preview inspect(Reader source) throws IOException {
        throw new UnsupportedOperationException("Inspect rows in order and return a catalog only after full validation");
    }
}
