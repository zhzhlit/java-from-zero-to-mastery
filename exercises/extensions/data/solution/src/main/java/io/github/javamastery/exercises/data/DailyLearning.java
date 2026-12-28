package io.github.javamastery.exercises.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.TreeMap;

public final class DailyLearning {
    static final String HEADER = "day\tcourse_code\tevents\tminutes";
    record Key(LocalDate day, String course) {}
    record Row(Key key, long events, long minutes) {}
    record Report(List<Row> rows, long duplicates, long rejected) {}

    static Report summarize(BufferedReader input, ZoneId zone) throws IOException {
        var batch = new Batch(zone);
        batch.read(input, "");
        return batch.report();
    }

    static final class Batch {
        private final ZoneId zone;
        private final HashMap<String, EventImport.Event> seen = new HashMap<>();
        private final TreeMap<Key, Row> groups = new TreeMap<>(Comparator.comparing(Key::day).thenComparing(Key::course));
        private long accepted;
        private long rejected;

        Batch(ZoneId zone) {
            this.zone = zone;
        }

        EventImport.Totals read(BufferedReader input, String prefix) throws IOException {
            var totals = EventImport.read(input, this::add, bad ->
                    System.err.println(prefix + "line=" + bad.line() + " reason=" + bad.reason()));
            accepted += totals.accepted();
            rejected += totals.rejected();
            return totals;
        }

        private void add(EventImport.Event event) {
            var previous = seen.putIfAbsent(event.id(), event);
            if (previous != null) {
                if (!previous.equals(event)) throw new IllegalArgumentException("Conflicting event ID: " + event.id());
                return;
            }
            var key = new Key(event.occurredAt().atZone(zone).toLocalDate(), event.course());
            groups.merge(key, new Row(key, 1, event.minutes()),
                    (a, b) -> new Row(key, a.events() + b.events(), a.minutes() + b.minutes()));
        }

        Report report() {
            return new Report(List.copyOf(groups.values()), accepted - seen.size(), rejected);
        }
    }

    private static void write(Report report, Appendable output) throws IOException {
        output.append(HEADER).append('\n');
        for (var row : report.rows()) {
            output.append(row.key().day() + "\t" + row.key().course() + "\t" + row.events() + "\t" + row.minutes() + "\n");
        }
    }

    static void publish(Report report, Path destination) throws IOException {
        if (report.rows().isEmpty()) throw new IOException("No valid events to publish");
        Path target = destination.toAbsolutePath();
        if (target.getParent() == null) throw new IOException("Expected a file path");
        Path temporary = Files.createTempFile(target.getParent(), ".daily-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                write(report, writer);
            }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException failure) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args.length > 2 || (args.length == 2 && args[1].isBlank())) {
            throw new IllegalArgumentException("Expected a business time zone and optional output file");
        }
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8.newDecoder()));
        var report = summarize(input, ZoneId.of(args[0]));
        if (args.length == 2) {
            publish(report, Path.of(args[1]));
        } else {
            write(report, System.out);
            if (System.out.checkError()) throw new IOException("Cannot write daily report");
        }
        System.err.println("duplicates=" + report.duplicates() + " rejected=" + report.rejected());
    }
}
