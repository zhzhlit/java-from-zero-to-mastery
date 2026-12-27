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
        throw new UnsupportedOperationException("Deduplicate events and group by business date and course");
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
