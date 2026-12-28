package io.github.javamastery.exercises.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.data.EventImport.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Implement EventImport.read first")
class EventImportTest {
    private final List<Event> events = new ArrayList<>();
    private final List<Rejection> rejected = new ArrayList<>();
    private static final String ROW = "e1\tJAVA-BASICS\t2026-01-02T00:15:00+08:00\t";

    private Totals load(String input) throws IOException {
        return read(new BufferedReader(new StringReader(input)), events::add, rejected::add);
    }

    @Test
    void normalizesOffsetsPreservesOrderAndContinuesAfterBadRows() throws IOException {
        assertEquals(new Totals(2, 2), load(HEADER + "\r\n" + ROW + "1\r\n" + ROW + "\n\n" + ROW + "1440"));
        var timestamp = Instant.parse("2026-01-01T16:15:00Z");
        assertEquals(List.of(new Event("e1", "JAVA-BASICS", timestamp, 1),
                new Event("e1", "JAVA-BASICS", timestamp, 1440)), events);
        assertEquals(List.of(new Rejection(3, Reason.MINUTES), new Rejection(4, Reason.COLUMNS)), rejected);
    }

    @Test
    void rejectsInvalidFieldsAndOverflowWithoutEchoingTheRow() throws IOException {
        var rows = List.of("x\ty\tz\t1\textra", ROW.replace("e1", "a b") + "5",
                ROW.replace("JAVA-BASICS", "") + "5", ROW.replace("+08:00", "") + "5",
                ROW.replace("01-02", "02-30") + "5", ROW + "0", ROW + "1441", ROW + "999999999999");
        assertEquals(new Totals(0, rows.size()), load(HEADER + "\n" + String.join("\n", rows)));
        assertEquals(List.of(Reason.COLUMNS, Reason.EVENT_ID, Reason.COURSE_CODE, Reason.TIMESTAMP,
                Reason.TIMESTAMP, Reason.MINUTES, Reason.MINUTES, Reason.MINUTES),
                rejected.stream().map(Rejection::reason).toList());
        assertTrue(events.isEmpty());
    }

    @Test
    void requiresTheExactHeaderEvenForAnEmptyBatch() throws IOException {
        assertEquals(new Totals(0, 0), load(HEADER));
        assertThrows(IOException.class, () -> load(""));
        assertThrows(IOException.class, () -> load("minutes\tevent_id\tcourse_code\toccurred_at\n" + ROW + "1"));
        assertTrue(events.isEmpty());
        assertTrue(rejected.isEmpty());
    }

    @Test
    void propagatesReadFailuresAfterValidRows() {
        var input = new BufferedReader(new StringReader("")) {
            private int line;

            @Override
            public String readLine() throws IOException {
                return switch (++line) {
                    case 1 -> HEADER;
                    case 2 -> ROW + "45";
                    default -> throw new IOException("Read interrupted");
                };
            }
        };
        assertThrows(IOException.class, () -> read(input, events::add, rejected::add));
        assertEquals(1, events.size());
        assertTrue(rejected.isEmpty());
    }

    @Test
    void propagatesConsumerFailureWithoutMarkingItAsBadData() {
        var input = new BufferedReader(new StringReader(HEADER + "\n" + ROW + "45"));
        assertThrows(IllegalStateException.class, () -> read(input, event -> {
            throw new IllegalStateException("Sink offline");
        }, rejected::add));
        assertTrue(rejected.isEmpty());
    }
}
