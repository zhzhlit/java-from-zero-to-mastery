package io.github.javamastery.exercises.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.data.DailyLearning.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete the event import and daily report first")
class DailyLearningTest {
    private Report report(String zone, String... rows) throws IOException {
        var data = EventImport.HEADER + "\n" + String.join("\n", rows);
        return summarize(new BufferedReader(new StringReader(data)), ZoneId.of(zone));
    }

    private Row row(int day, String course, int count, int minutes) {
        return new Row(new Key(LocalDate.of(2026, 1, day), course), count, minutes);
    }

    @Test
    void groupsAtBusinessMidnightAndSortsByDateThenCourse() throws IOException {
        String before = "a\tZ\t2026-01-01T15:59:59Z\t45";
        String after = "b\tZ\t2026-01-01T16:00:00Z\t60";
        String other = "c\tA\t2026-01-01T16:00:00Z\t10";
        assertEquals(List.of(row(1, "Z", 1, 45), row(2, "A", 1, 10), row(2, "Z", 1, 60)),
                report("Asia/Shanghai", after, before, other).rows());
        assertEquals(List.of(row(1, "Z", 2, 105)), report("UTC", after, before).rows());
    }

    @Test
    void countsEquivalentInstantsOnceAndKeepsBadRowsSeparate() throws IOException {
        var actual = report("UTC", "bad", "a\tX\t2026-01-02T00:00:00+08:00\t45",
                "a\tX\t2026-01-01T16:00:00Z\t45");
        assertEquals(new Report(List.of(row(1, "X", 1, 45)), 1, 1), actual);
        assertEquals(new Report(List.of(), 0, 0), report("UTC"));
    }

    @Test
    void rejectsConflictsEvenAcrossDaysOrCourses() {
        String first = "a\tX\t2026-01-01T00:00:00Z\t10";
        for (String next : List.of(first.replace("01T", "02T"), first.replace("X", "Y"), first + "0")) {
            assertThrows(IllegalArgumentException.class, () -> report("UTC", first, next));
        }
    }
}
