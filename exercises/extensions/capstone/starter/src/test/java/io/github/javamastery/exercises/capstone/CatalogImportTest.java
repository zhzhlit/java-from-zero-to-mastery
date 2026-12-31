package io.github.javamastery.exercises.capstone;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.List;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.capstone.CatalogImport.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete CatalogImport.inspect first")
class CatalogImportTest {
    @Test
    void listsValidatedCoursesInInputOrder() throws IOException {
        var preview = inspect(new StringReader(" sql \tSQL\t30\r\n\r\njava\t Java \t60"));
        assertEquals(List.of(new Course("sql", "SQL", 30), new Course("java", "Java", 60)), preview.courses());
        assertTrue(preview.issues().isEmpty());
        assertThrows(UnsupportedOperationException.class, preview.courses()::clear);
    }

    @Test
    void returnsNoPartialCatalogAndKeepsPhysicalLineNumbers() throws IOException {
        var preview = inspect(new StringReader("a\tJava\t10\n\na\tSQL\t20\nb\tJVM\t\nc\tSQL\t30\n\t\t"));
        assertTrue(preview.courses().isEmpty());
        assertEquals(List.of(3L, 4L, 6L), preview.issues().stream().map(Issue::line).toList());
        assertEquals("Duplicate course id", preview.issues().getFirst().reason());
    }

    @Test
    void rejectsInvalidDurationWithoutClaimingTheId() throws IOException {
        var preview = inspect(new StringReader("a\tJava\t2147483648\na\tJava\t2\nb\tJVM\t0"));
        assertEquals(List.of(1L, 3L), preview.issues().stream().map(Issue::line).toList());
    }

    @Test
    void propagatesReadFailuresWithoutClosingTheCallerReader() {
        var failure = new IOException("read interrupted");
        var reader = new Reader() {
            @Override
            public int read(char[] buffer, int offset, int length) throws IOException {
                throw failure;
            }

            @Override
            public void close() {
                fail("Caller owns the reader");
            }
        };
        assertSame(failure, assertThrows(IOException.class, () -> inspect(reader)));
    }
}
