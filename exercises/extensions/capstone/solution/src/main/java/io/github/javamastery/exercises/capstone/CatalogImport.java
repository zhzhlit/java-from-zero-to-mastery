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
    private static final char BOM = '\uFEFF';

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
        var reader = source instanceof BufferedReader buffered ? buffered : new BufferedReader(source);
        var courses = new ArrayList<Course>();
        var issues = new ArrayList<Issue>();
        var ids = new HashSet<String>();
        long line = 0;
        for (String row; (row = reader.readLine()) != null; ) {
            line++;
            // A UTF-8 BOM is a file prefix, not part of a course field.
            if (line == 1 && !row.isEmpty() && row.charAt(0) == BOM) {
                row = row.substring(1);
            }
            if (row.indexOf(BOM) >= 0) {
                issues.add(new Issue(line, "BOM is only allowed at the start of the file"));
                continue;
            }
            if (row.isBlank() && row.indexOf('\t') < 0) continue;
            // Keep trailing empty fields, which are invalid rather than absent.
            String[] fields = row.split("\t", -1);
            if (fields.length != 3 || fields[0].isBlank() || fields[1].isBlank()) {
                issues.add(new Issue(line, "Expected id, title and minutes"));
                continue;
            }
            int minutes;
            try {
                minutes = Integer.parseInt(fields[2].strip());
                if (minutes <= 0) throw new NumberFormatException();
            } catch (NumberFormatException invalid) {
                issues.add(new Issue(line, "Minutes must be a positive int"));
                continue;
            }
            String id = fields[0].strip();
            if (!ids.add(id)) {
                issues.add(new Issue(line, "Duplicate course id"));
                continue;
            }
            courses.add(new Course(id, fields[1].strip(), minutes));
        }
        return new Preview(courses, issues);
    }
}
