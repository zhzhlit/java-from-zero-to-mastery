package io.github.javamastery.flagship.web;

import java.util.HashSet;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
class ProgressStats {
    record Result(String state, int attempts, Integer completedCount, Long completedMinutes) {}
    private record Job(String learner, String code, UUID revision) {}
    private static final Logger log = LoggerFactory.getLogger(ProgressStats.class);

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
        var jobs = jdbc.query("""
                SELECT learner, course_code, revision FROM progress_stats
                WHERE state = 'PENDING' ORDER BY attempts, learner, course_code LIMIT 50
                """, (row, index) -> new Job(row.getString(1), row.getString(2), row.getObject(3, UUID.class)));
        for (Job job : jobs) {
            try {
                refresh(job);
            } catch (DataAccessException failure) {
                log.warn("Statistics refresh failed for revision {}", job.revision(), failure);
                jdbc.update("""
                        UPDATE progress_stats SET state = CASE WHEN attempts >= 2 THEN 'FAILED' ELSE 'PENDING' END,
                            attempts = attempts + 1
                        WHERE learner = ? AND course_code = ? AND revision = ? AND state = 'PENDING'
                        """, job.learner(), job.code(), job.revision());
            }
        }
    }

    private void refresh(Job job) {
        var ids = new HashSet<>(courses.completedLessonIds(job.code(), job.learner().isEmpty() ? null : job.learner()));
        long minutes = courses.lessons(job.code()).stream().filter(lesson -> ids.contains(lesson.id()))
                .mapToLong(CourseData.Lesson::durationMinutes).sum();
        // A newer completion may have replaced the job while the worker was reading.
        jdbc.update("""
                UPDATE progress_stats SET state = 'READY', completed_count = ?, completed_minutes = ?
                WHERE learner = ? AND course_code = ? AND revision = ? AND state = 'PENDING'
                """, ids.size(), minutes, job.learner(), job.code(), job.revision());
    }
}
