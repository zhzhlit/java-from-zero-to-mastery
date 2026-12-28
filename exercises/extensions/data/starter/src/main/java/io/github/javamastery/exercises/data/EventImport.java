package io.github.javamastery.exercises.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public final class EventImport {
    static final String HEADER = "event_id\tcourse_code\toccurred_at\tminutes";
    private static final Pattern ID = Pattern.compile("[a-zA-Z0-9_-]{1,32}");
    private static final Pattern MINUTES = Pattern.compile("[1-9][0-9]{0,3}");

    public record Event(String id, String course, Instant occurredAt, int minutes) {}
    public record Totals(long accepted, long rejected) {}
    public enum Reason { COLUMNS, EVENT_ID, COURSE_CODE, TIMESTAMP, MINUTES }
    public record Rejection(long line, Reason reason) {}

    public static Totals read(BufferedReader input, Consumer<Event> accept, Consumer<Rejection> reject)
            throws IOException {
        requireHeader(input);
        return readRows(input, accept, reject);
    }

    private static void requireHeader(BufferedReader input) throws IOException {
        if (!HEADER.equals(input.readLine())) throw new IOException("Unexpected event header");
    }

    private static Totals readRows(BufferedReader input, Consumer<Event> accept, Consumer<Rejection> reject)
            throws IOException {
        throw new UnsupportedOperationException("Validate the header and stream accepted events and rejections");
    }

    public static void main(String[] args) throws IOException {
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8.newDecoder()));
        requireHeader(input);
        System.out.println(HEADER);
        var totals = readRows(input, event -> System.out.printf(java.util.Locale.ROOT, "%s\t%s\t%s\t%d%n",
                        event.id(), event.course(), event.occurredAt(), event.minutes()),
                rejected -> System.err.println("line=" + rejected.line() + " reason=" + rejected.reason()));
        if (System.out.checkError()) throw new IOException("Cannot write event output");
        System.err.println("accepted=" + totals.accepted() + " rejected=" + totals.rejected());
    }
}
