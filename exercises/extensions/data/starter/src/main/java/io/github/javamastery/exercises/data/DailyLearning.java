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
        throw new UnsupportedOperationException("Deduplicate events and group by business date and course");
    }

    private static void write(Report report, Appendable output) throws IOException {
        output.append(HEADER).append('\n');
        for (var row : report.rows()) {
            output.append(row.key().day() + "\t" + row.key().course() + "\t" + row.events() + "\t" + row.minutes() + "\n");
        }
    }

    static void publish(Report report, Path destination) throws IOException {
        throw new UnsupportedOperationException("Publish a nonempty report atomically and clean up on failure");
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
