package io.github.javamastery.exercises.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;

final class Reconciliation {
    static void verify(DailyLearning.Report report, Path expected) throws IOException {
        var remaining = new LinkedHashMap<DailyLearning.Key, DailyLearning.Row>();
        for (var row : report.rows()) remaining.put(row.key(), row);
        try (var reader = Files.newBufferedReader(expected)) {
            if (!DailyLearning.HEADER.equals(reader.readLine())) throw new IOException("Unexpected control header");
            String line;
            long number = 1;
            while ((line = reader.readLine()) != null) {
                number++;
                var fields = line.split("\\t", -1);
                if (fields.length != 4) throw new IOException("Invalid control row " + number);
                DailyLearning.Key key;
                try {
                    key = new DailyLearning.Key(LocalDate.parse(fields[0]), fields[1]);
                } catch (DateTimeParseException invalid) {
                    throw new IOException("Invalid control date at row " + number, invalid);
                }
                var actual = remaining.remove(key);
                if (actual == null) throw new IOException("Duplicate or unmatched control key at row " + number + ": " + key);
                if (!Long.toString(actual.events()).equals(fields[2]) || !Long.toString(actual.minutes()).equals(fields[3])) {
                    throw new IOException("Mismatch for " + key + ": actual events=" + actual.events()
                            + " minutes=" + actual.minutes() + ", control row " + number);
                }
            }
        }
        if (!remaining.isEmpty()) throw new IOException("Missing control key: " + remaining.firstEntry().getKey());
    }
}
