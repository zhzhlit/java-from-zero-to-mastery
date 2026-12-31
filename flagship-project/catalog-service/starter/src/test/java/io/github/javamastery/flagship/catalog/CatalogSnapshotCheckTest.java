package io.github.javamastery.flagship.catalog;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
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

    private static Result check(String... args) {
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        int code = CatalogSnapshotCheck.run(args, new PrintStream(stdout, false, UTF_8),
                new PrintStream(stderr, false, UTF_8));
        return new Result(code, stdout.toString(UTF_8), stderr.toString(UTF_8));
    }

    private record Result(int code, String stdout, String stderr) {}
}
