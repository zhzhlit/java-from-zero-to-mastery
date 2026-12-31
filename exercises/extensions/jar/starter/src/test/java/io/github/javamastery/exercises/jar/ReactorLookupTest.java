package io.github.javamastery.exercises.jar;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

@Disabled("Implement the Maven reactor module lookup")
class ReactorLookupTest {
    @TempDir Path work;

    @Test
    void findsDeclaredNestedModulesWithoutReadingProfileOrParentAsModules() throws Exception {
        pom(work, """
                <artifactId>root</artifactId>
                <modules><module>group</module><module>group</module></modules>
                <profiles><profile><modules><module>missing</module></modules></profile></profiles>
                """);
        pom(work.resolve("group"), """
                <artifactId>group</artifactId>
                <modules><module>lesson</module></modules>
                """);
        pom(work.resolve("group/lesson"), """
                <parent><artifactId>parent-name</artifactId></parent>
                <artifactId>actual-solution</artifactId>
                """);
        pom(work.resolve("unlisted"), "<artifactId>actual-unlisted</artifactId>");

        var expected = List.of(new ReactorLookup.Module("actual-solution", Path.of("group", "lesson")));
        assertEquals(expected, ReactorLookup.find(work, "ACTUAL"));
        assertEquals(expected, ReactorLookup.find(work, "group/lesson"));
        assertTrue(ReactorLookup.find(work, "parent-name").isEmpty());
    }

    @Test
    void keepsReadFailureSeparateFromNoMatchAndDoesNotEmitPartialResults() throws IOException {
        pom(work, "<artifactId>root</artifactId>");
        assertEquals(2, run().code());
        assertEquals(3, run(work.toString(), "missing").code());
        var success = run(work.toString(), "root");
        assertEquals(0, success.code());
        assertEquals("root\t.", success.stdout().strip());

        pom(work, "<artifactId>root</artifactId><modules><module>missing</module></modules>");
        var failed = run(work.toString(), "root");
        assertEquals(4, failed.code());
        assertEquals("", failed.stdout());
        assertTrue(failed.stderr().contains("missing"));
    }

    @Test
    void rejectsDoctypeAndModulesOutsideTheSelectedRepository() throws IOException {
        var repository = work.resolve("repo");
        pom(repository, "<artifactId>root</artifactId><modules><module>../outside</module></modules>");
        pom(work.resolve("outside"), "<artifactId>external</artifactId>");

        assertThrows(IOException.class, () -> ReactorLookup.find(repository, "external"));

        Files.writeString(repository.resolve("pom.xml"), """
                <!DOCTYPE project>
                <project xmlns="http://maven.apache.org/POM/4.0.0"><artifactId>root</artifactId></project>
                """);
        assertThrows(IOException.class, () -> ReactorLookup.find(repository, "root"));
    }

    private static void pom(Path directory, String tags) throws IOException {
        Files.createDirectories(directory);
        Files.writeString(directory.resolve("pom.xml"),
                "<project xmlns=\"http://maven.apache.org/POM/4.0.0\">" + tags + "</project>");
    }

    private static Result run(String... args) {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        int code = ReactorLookup.run(args, new PrintStream(out, false, UTF_8), new PrintStream(err, false, UTF_8));
        return new Result(code, out.toString(UTF_8), err.toString(UTF_8));
    }

    record Result(int code, String stdout, String stderr) {}
}
