package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
class ProgressStats {
    record Delivery(UUID revision, int attempts) {}
    record Notice(String courseCode, OffsetDateTime notifiedAt) {}
    record Result(String state, int attempts, Integer completedCount, Long completedMinutes,
                  @JsonInclude(JsonInclude.Include.NON_NULL) UUID failedRevision) {}

    private final JdbcTemplate jdbc;
    private final CourseRepository courses;

    ProgressStats(JdbcTemplate jdbc, CourseRepository courses) {
        this.jdbc = jdbc;
        this.courses = courses;
    }

    private String courseCode(String input) {
        String code = input.strip().toUpperCase(Locale.ROOT);
        courses.find(code).orElseThrow(() -> new CourseNotFoundException("Course not found"));
        return code;
    }

    boolean retry(String input, String learner, UUID revision) {
        throw new UnsupportedOperationException("Requeue only the matching failed revision");
    }

    Result read(String input, String learner) {
        String code = courseCode(input);
        return jdbc.query("""
                SELECT state, attempts, completed_count, completed_minutes,
                       CASE WHEN state = 'FAILED' THEN revision END
                FROM progress_stats WHERE learner = ? AND course_code = ?
                """, (row, index) -> new Result(row.getString(1), row.getInt(2),
                row.getObject(3, Integer.class), row.getObject(4, Long.class), row.getObject(5, UUID.class)), learner, code)
                .stream().findFirst().orElse(new Result("READY", 0, 0, 0L, null));
    }

    List<Notice> notices(String learner) {
        throw new UnsupportedOperationException("Read completion notices for this learner only");
    }

    List<Delivery> pending() {
        return jdbc.query("""
                SELECT revision, attempts FROM progress_stats
                WHERE state = 'PENDING' ORDER BY attempts, learner, course_code LIMIT 50
                """, (row, index) -> new Delivery(row.getObject(1, UUID.class), row.getInt(2)));
    }

    void refreshPending() {
        throw new UnsupportedOperationException("Refresh pending jobs and guard updates by revision");
    }

    void consume(Delivery delivery) {
        throw new UnsupportedOperationException("Consume only the current revision and attempt");
    }
}
