package io.github.javamastery.exercises.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.TreeMap;

public final class DailyLearning {
    record Key(LocalDate day, String course) {}
    record Row(Key key, long events, long minutes) {}
    record Report(List<Row> rows, long duplicates, long rejected) {}

    static Report summarize(BufferedReader input, ZoneId zone) throws IOException {
        var seen = new HashMap<String, EventImport.Event>();
        var groups = new TreeMap<Key, Row>(Comparator.comparing(Key::day).thenComparing(Key::course));
        var totals = EventImport.read(input, event -> {
            var previous = seen.putIfAbsent(event.id(), event);
            if (previous != null) {
                if (!previous.equals(event)) throw new IllegalArgumentException("Conflicting event ID: " + event.id());
                return;
            }
            var key = new Key(event.occurredAt().atZone(zone).toLocalDate(), event.course());
            groups.merge(key, new Row(key, 1, event.minutes()),
                    (a, b) -> new Row(key, a.events() + b.events(), a.minutes() + b.minutes()));
        }, bad -> System.err.println("line=" + bad.line() + " reason=" + bad.reason()));
        return new Report(List.copyOf(groups.values()), totals.accepted() - seen.size(), totals.rejected());
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1) throw new IllegalArgumentException("Expected one business time zone");
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8.newDecoder()));
        var report = summarize(input, ZoneId.of(args[0]));
        System.out.println("day\tcourse_code\tevents\tminutes");
        for (var row : report.rows()) {
            System.out.println(row.key().day() + "\t" + row.key().course() + "\t" + row.events() + "\t" + row.minutes());
        }
        if (System.out.checkError()) throw new IOException("Cannot write daily report");
        System.err.println("duplicates=" + report.duplicates() + " rejected=" + report.rejected());
    }
}
