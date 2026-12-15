package io.github.javamastery.flagship.web;

import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
class ProgressStats {
    record Result(String state, int attempts, Integer completedCount, Long completedMinutes) {}

    private final JdbcTemplate jdbc;
    private final CourseRepository courses;

    ProgressStats(JdbcTemplate jdbc, CourseRepository courses) {
        this.jdbc = jdbc;
        this.courses = courses;
    }

    Result read(String input, String learner) {
        String code = input.strip().toUpperCase(Locale.ROOT);
        courses.find(code).orElseThrow(() -> new CourseNotFoundException("Course not found"));
        return jdbc.query("""
                SELECT state, attempts, completed_count, completed_minutes
                FROM progress_stats WHERE learner = ? AND course_code = ?
                """, (row, index) -> new Result(row.getString(1), row.getInt(2),
                row.getObject(3, Integer.class), row.getObject(4, Long.class)), learner, code)
                .stream().findFirst().orElse(new Result("READY", 0, 0, 0L));
    }

    void refreshPending() {
        throw new UnsupportedOperationException("Refresh pending jobs and guard updates by revision");
    }
}
