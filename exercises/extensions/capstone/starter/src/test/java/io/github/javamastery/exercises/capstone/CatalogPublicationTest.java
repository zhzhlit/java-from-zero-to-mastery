package io.github.javamastery.exercises.capstone;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete preflight and CatalogPublication first")
class CatalogPublicationTest {
    @TempDir
    Path directory;

    @Test
    void replacesTheOldFileWithNormalizedRows() throws IOException {
        var source = Files.writeString(directory.resolve("input.tsv"), " a \t Java \t030\r\nb\tSQL\t40");
        var target = Files.writeString(directory.resolve("live.tsv"), "old\tOld\t1\n");
        var result = CatalogPublication.publish(source, target);

        assertTrue(result.published());
        assertEquals("a\tJava\t30\nb\tSQL\t40\n", Files.readString(target));
        try (var reader = Files.newBufferedReader(target)) {
            assertEquals(result.preview(), CatalogImport.inspect(reader));
        }
        assertEquals(Set.of(source, target), files());
    }

    @Test
    void rejectsMalformedAndEmptyInputWithoutChangingTheOldFile() throws IOException {
        var target = Files.writeString(directory.resolve("live.tsv"), "old\tOld\t1\n");
        var source = Files.writeString(directory.resolve("input.tsv"), "a\tJava\t30\nbad\n");
        var malformed = CatalogPublication.publish(source, target);
        assertFalse(malformed.published());
        assertEquals(2L, malformed.preview().issues().getFirst().line());
        Files.writeString(source, "\n");
        var empty = CatalogPublication.publish(source, target);
        assertFalse(empty.published());
        assertTrue(empty.preview().issues().isEmpty());

        assertEquals("old\tOld\t1\n", Files.readString(target));
        assertEquals(Set.of(source, target), files());
    }

    @Test
    void failedRenameKeepsTheDestinationAndCleansUpTheTemporaryFile() throws IOException {
        var source = Files.writeString(directory.resolve("input.tsv"), "a\tJava\t30\n");
        var target = Files.createDirectory(directory.resolve("live.tsv"));
        var existing = Files.writeString(target.resolve("keep.txt"), "keep");

        assertThrows(IOException.class, () -> CatalogPublication.publish(source, target));
        assertEquals("keep", Files.readString(existing));
        assertEquals(Set.of(source, target), files());
    }

    @Test
    void sourceReadFailureDoesNotCreateTheDestination() throws IOException {
        var target = directory.resolve("live.tsv");
        assertThrows(IOException.class, () -> CatalogPublication.publish(directory.resolve("missing.tsv"), target));
        assertTrue(files().isEmpty());
    }

    private Set<Path> files() throws IOException {
        try (var entries = Files.list(directory)) {
            return entries.collect(Collectors.toSet());
        }
    }
}
