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

    @Test
    void pairsBothSidesFromOneMatchAndUsesPathsForRepeatedArtifactIds() throws IOException {
        pom(work, "<artifactId>root</artifactId><modules><module>topic</module><module>other</module></modules>");
        exercise("topic", "shared-name", "topic-solution");
        pom(work.resolve("other"), "<groupId>another.group</groupId><artifactId>shared-name</artifactId>");

        var result = run("--pair", work.toString(), "topic-solution");

        assertEquals(0, result.code(), result.stderr());
        String starter = Path.of("topic", "starter").toString();
        String solution = Path.of("topic", "solution").toString();
        assertEquals(List.of("starter\t" + starter + "\t" + starter,
                "solution\t:topic-solution\t" + solution), result.stdout().lines().toList());
        assertEquals("", result.stderr());
    }

    @Test
    void rejectsAmbiguousTopicsAndDoesNotPairAnUndeclaredSibling() throws IOException {
        pom(work, """
                <artifactId>root</artifactId>
                <modules><module>network-basics</module><module>network-review</module><module>partial</module></modules>
                """);
        exercise("network-basics", "network-basic-starter", "network-basic-solution");
        exercise("network-review", "network-review-starter", "network-review-solution");
        var partial = work.resolve("partial");
        pom(partial, "<artifactId>partial</artifactId><modules><module>starter</module></modules>");
        pom(partial.resolve("starter"), "<artifactId>partial-starter</artifactId>");
        pom(partial.resolve("solution"), "<artifactId>partial-solution</artifactId>");

        var ambiguous = run("--pair", work.toString(), "network");
        assertEquals(5, ambiguous.code());
        assertEquals("", ambiguous.stdout());
        assertEquals(List.of("Multiple matching starter/solution pairs:", "network-basics", "network-review"),
                ambiguous.stderr().lines().toList());
        assertEquals(3, run("--pair", work.toString(), "partial").code());

        var inventory = run("--list-pairs", work.toString(), "network");
        assertEquals(0, inventory.code(), inventory.stderr());
        assertEquals(List.of("topic\tstarterSelector\tsolutionSelector",
                "network-basics\t:network-basic-starter\t:network-basic-solution",
                "network-review\t:network-review-starter\t:network-review-solution"),
                inventory.stdout().lines().toList());
        assertEquals(inventory, run("--list-pairs", work.toString()));
        var absent = run("--list-pairs", work.toString(), "partial");
        assertEquals(3, absent.code());
        assertEquals("", absent.stdout());
        assertEquals(2, run("--list-pairs", work.toString(), " ").code());
    }

    @Test
    void auditsDeclaredPairsAndReadmesOnlyInsideTheRequestedScope() throws IOException {
        pom(work, """
                <artifactId>root</artifactId>
                <modules><module>exercises/good</module><module>exercises/partial</module><module>outside</module></modules>
                """);
        exercise("exercises/good", "good-starter", "good-solution");
        Files.writeString(work.resolve("exercises/good/README.md"), "# Exercise");
        var partial = work.resolve("exercises/partial");
        pom(partial, "<artifactId>partial</artifactId><modules><module>starter</module></modules>");
        pom(partial.resolve("starter"), "<artifactId>partial-starter</artifactId>");
        pom(partial.resolve("solution"), "<artifactId>unlisted-solution</artifactId>");
        exercise("outside", "outside-starter", "outside-solution");

        var audited = run("--check-pairs", work.toString(), "exercises");
        assertEquals(6, audited.code());
        assertEquals("", audited.stdout());
        assertEquals(List.of("exercises/partial: missing reactor module solution",
                "exercises/partial: missing repository README.md"), audited.stderr().lines().toList());
        var good = run("--check-pairs", work.toString(), "exercises/good");
        assertEquals(0, good.code(), good.stderr());
        assertEquals("Verified exercise pairs: 1", good.stdout().strip());
        assertEquals(3, run("--check-pairs", work.toString(), "absent").code());
        assertEquals(2, run("--check-pairs", work.toString(), "../escape").code());
    }

    @Test
    void auditFindsAWholeUnlistedExerciseButIgnoresGeneratedAndNonMavenDirectories() throws IOException {
        pom(work, "<artifactId>root</artifactId><modules><module>exercises/declared</module></modules>");
        exercise("exercises/declared", "declared-starter", "declared-solution");
        Files.writeString(work.resolve("exercises/declared/README.md"), "# Declared");

        exercise("exercises/unlisted", "unlisted-starter", "unlisted-solution");
        Files.writeString(work.resolve("exercises/unlisted/README.md"), "# Unlisted");
        exercise("exercises/declared/target/copied", "copied-starter", "copied-solution");
        exercise("exercises/.fixtures/hidden", "hidden-starter", "hidden-solution");
        Files.createDirectories(work.resolve("exercises/node-example/starter"));
        Files.createDirectories(work.resolve("exercises/node-example/solution"));

        var audit = run("--check-pairs", work.toString(), "exercises");
        assertEquals(6, audit.code());
        assertEquals("", audit.stdout());
        assertEquals(List.of("exercises/unlisted: missing reactor module starter",
                "exercises/unlisted: missing reactor module solution"), audit.stderr().lines().toList());
        assertEquals(3, run("--pair", work.toString(), "unlisted").code());
    }

    private void exercise(String topic, String starter, String solution) throws IOException {
        Path directory = work.resolve(topic);
        pom(directory, "<artifactId>" + topic + "-exercise</artifactId>"
                + "<modules><module>starter</module><module>solution</module></modules>");
        pom(directory.resolve("starter"), "<groupId>exercise.group</groupId><artifactId>" + starter + "</artifactId>");
        pom(directory.resolve("solution"), "<groupId>exercise.group</groupId><artifactId>" + solution + "</artifactId>");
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
