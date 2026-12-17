package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
class ProgressStats {
    record Delivery(UUID revision, int attempts) {}
    record Notice(String courseCode, OffsetDateTime notifiedAt) {}
    record Result(String state, int attempts, Integer completedCount, Long completedMinutes,
                  @JsonInclude(JsonInclude.Include.NON_NULL) UUID failedRevision) {}
    private record Job(String learner, String code, UUID revision, int attempts) {}
    private static final Logger log = LoggerFactory.getLogger(ProgressStats.class);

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
        return jdbc.update("""
                UPDATE progress_stats SET state = 'PENDING', attempts = 0, revision = RANDOM_UUID()
                WHERE learner = ? AND course_code = ? AND revision = ? AND state = 'FAILED'
                """, learner, courseCode(input), revision) == 1;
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
        return jdbc.query("""
                SELECT course_code, notified_at FROM progress_stats
                WHERE learner = ? AND notified_at IS NOT NULL
                ORDER BY notified_at DESC, course_code
                """, (row, index) -> new Notice(row.getString(1), row.getObject(2, OffsetDateTime.class)), learner);
    }

    List<Delivery> pending() {
        return jdbc.query("""
                SELECT revision, attempts FROM progress_stats
                WHERE state = 'PENDING' ORDER BY attempts, learner, course_code LIMIT 50
                """, (row, index) -> new Delivery(row.getObject(1, UUID.class), row.getInt(2)));
    }

    void refreshPending() {
        jdbc.query("""
                SELECT learner, course_code, revision, attempts FROM progress_stats
                WHERE state = 'PENDING' ORDER BY attempts, learner, course_code LIMIT 50
                """, (row, index) -> new Job(row.getString(1), row.getString(2),
                row.getObject(3, UUID.class), row.getInt(4))).forEach(this::process);
    }

    void consume(Delivery delivery) {
        jdbc.query("""
                SELECT learner, course_code FROM progress_stats
                WHERE revision = ? AND attempts = ? AND state = 'PENDING'
                """, (row, index) -> new Job(row.getString(1), row.getString(2), delivery.revision(), delivery.attempts()),
                delivery.revision(), delivery.attempts()).forEach(this::process);
    }

    private void process(Job job) {
        try {
            refresh(job);
        } catch (DataAccessException failure) {
            log.warn("Statistics refresh failed for revision {}", job.revision(), failure);
            jdbc.update("""
                    UPDATE progress_stats SET state = CASE WHEN attempts >= 2 THEN 'FAILED' ELSE 'PENDING' END,
                        attempts = attempts + 1
                    WHERE learner = ? AND course_code = ? AND revision = ? AND attempts = ? AND state = 'PENDING'
                    """, job.learner(), job.code(), job.revision(), job.attempts());
        }
    }

    private void refresh(Job job) {
        var ids = new HashSet<>(courses.completedLessonIds(job.code(), job.learner().isEmpty() ? null : job.learner()));
        var lessons = courses.lessons(job.code());
        boolean complete = !lessons.isEmpty() && ids.size() == lessons.size();
        long minutes = lessons.stream().filter(lesson -> ids.contains(lesson.id()))
                .mapToLong(CourseData.Lesson::durationMinutes).sum();
        // A newer completion may have replaced the job while the worker was reading.
        jdbc.update("""
                UPDATE progress_stats SET state = 'READY', completed_count = ?, completed_minutes = ?,
                    notified_at = CASE WHEN ? AND notified_at IS NULL THEN CURRENT_TIMESTAMP ELSE notified_at END
                WHERE learner = ? AND course_code = ? AND revision = ? AND attempts = ? AND state = 'PENDING'
                """, ids.size(), minutes, complete, job.learner(), job.code(), job.revision(), job.attempts());
    }
}
