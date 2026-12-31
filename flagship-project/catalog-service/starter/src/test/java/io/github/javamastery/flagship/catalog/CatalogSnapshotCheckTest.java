package io.github.javamastery.flagship.catalog;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

@Disabled("Implement the offline snapshot check first")
class CatalogSnapshotCheckTest {
    @TempDir Path work;

    @Test
    void reportsTheNumberOfPreparedCoursesForAValidFile() throws IOException {
        String file = new ClassPathResource("catalog-external-fixture.json").getFile().getAbsolutePath();
        var result = check("--check-catalog-snapshot", file);

        assertEquals(0, result.code(), result.stderr());
        assertEquals("Validated catalog courses: 1", result.stdout().strip());
        assertEquals("", result.stderr());
    }

    @Test
    void rejectsMissingArgumentsWithoutAStartupAttempt() {
        var missing = check("--check-catalog-snapshot");
        assertEquals(2, missing.code());
        assertTrue(missing.stderr().startsWith("Usage:"));
        assertEquals("", missing.stdout());
    }

    @Test
    void rejectsTheSameInvalidDataAsServerStartup() throws IOException {
        var file = Files.writeString(work.resolve("bad catalog.json"), "[]");
        var result = check("--check-catalog-snapshot", file.toString());

        assertEquals(3, result.code());
        assertTrue(result.stderr().contains("Catalog snapshot must contain courses"), result.stderr());
        assertEquals("", result.stdout());
    }

    @Test
    void upgradeRejectsRemovedCoursesAndLessonsWithoutPartialSuccess() throws IOException {
        var baseline = catalog("baseline.json", course("CORE", "first", "second"), course("OLD", "legacy"));
        var candidate = catalog("candidate.json", course("CORE", "first"), course("NEW", "intro"));

        var result = check("--check-catalog-upgrade", baseline.toString(), candidate.toString());

        assertEquals(4, result.code());
        assertEquals("", result.stdout());
        assertEquals(List.of("Removed lesson: CORE/second", "Removed course: OLD"), result.stderr().lines().toList());
    }

    @Test
    void upgradeAcceptsAdditionsMetadataChangesAndReordering() throws IOException {
        var baseline = catalog("baseline.json", course("CORE", "first", "second"));
        var candidate = catalog("candidate.json", course("NEW", "intro"),
                course("CORE", "third", "second", "first").replace("Title", "Updated"));

        var result = check("--check-catalog-upgrade", baseline.toString(), candidate.toString());

        assertEquals(0, result.code(), result.stderr());
        assertEquals("Compatible catalog courses: 2", result.stdout().strip());
        assertEquals("", result.stderr());
    }

    @Test
    void upgradeDoesNotCompareAgainstAnInvalidBaseline() throws IOException {
        var baseline = Files.writeString(work.resolve("baseline.json"), "[]");
        var candidate = catalog("candidate.json", course("CORE", "first"));
        var result = check("--check-catalog-upgrade", baseline.toString(), candidate.toString());

        assertEquals(3, result.code());
        assertTrue(result.stderr().contains("Catalog snapshot must contain courses"));
        assertEquals("", result.stdout());
        assertEquals(2, check("--check-catalog-upgrade", baseline.toString()).code());
    }

    private Path catalog(String name, String... courses) throws IOException {
        return Files.writeString(work.resolve(name), "[" + String.join(",", courses) + "]");
    }

    private static String course(String code, String... ids) {
        var lessons = java.util.Arrays.stream(ids)
                .map(id -> """
                        {"id":"%s","title":"Lesson","durationMinutes":30}
                        """.formatted(id))
                .toList();
        return """
                {"code":"%s","title":"Title","level":"CORE","lessons":[%s]}
                """.formatted(code, String.join(",", lessons));
    }

    private static Result check(String... args) {
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        int code = CatalogSnapshotCheck.run(args, new PrintStream(stdout, false, UTF_8),
                new PrintStream(stderr, false, UTF_8));
        return new Result(code, stdout.toString(UTF_8), stderr.toString(UTF_8));
    }

    private record Result(int code, String stdout, String stderr) {}
}
