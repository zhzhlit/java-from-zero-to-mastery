package io.github.javamastery.flagship.web;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class CourseRepository {
    private static final RowMapper<CourseData.Summary> COURSE = (row, index) ->
            new CourseData.Summary(row.getString("course_code"), row.getString("title"), row.getString("level"));

    private final JdbcTemplate jdbc;

    CourseRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    List<CourseData.Summary> list() {
        return jdbc.query("SELECT course_code, title, level FROM course ORDER BY course_code", COURSE);
    }

    long count() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM course", Long.class);
    }

    List<CourseData.Summary> page(long offset, int size) {
        return jdbc.query("""
                SELECT course_code, title, level FROM course
                ORDER BY course_code LIMIT ? OFFSET ?
                """, COURSE, size, offset);
    }

    Optional<CourseData.Summary> find(String code) {
        return jdbc.query("SELECT course_code, title, level FROM course WHERE course_code = ?", COURSE, code)
                .stream().findFirst();
    }

    List<CourseData.Lesson> lessons(String code) {
        return jdbc.query("""
                SELECT lesson_id, title, duration_minutes FROM lesson
                WHERE course_code = ? ORDER BY display_order
                """, (row, index) -> new CourseData.Lesson(row.getString("lesson_id"),
                row.getString("title"), row.getInt("duration_minutes")), code);
    }

    List<String> completedLessonIds(String code, String learner) {
        if (learner != null) {
            return jdbc.queryForList("""
                    SELECT l.lesson_id FROM lesson l
                    JOIN learner_completion c ON c.course_code = l.course_code AND c.lesson_id = l.lesson_id
                    WHERE l.course_code = ? AND c.learner = ? ORDER BY l.display_order
                    """, String.class, code, learner);
        }
        return jdbc.queryForList("""
                SELECT lesson.lesson_id FROM lesson
                JOIN completed_lesson ON completed_lesson.course_code = lesson.course_code
                    AND completed_lesson.lesson_id = lesson.lesson_id
                WHERE lesson.course_code = ? ORDER BY lesson.display_order
                """, String.class, code);
    }

    @Transactional
    public void setCompletion(String code, String lessonId, boolean completed, String learner) {
        jdbc.update("""
                MERGE INTO progress_stats
                    (learner, course_code, revision, state, attempts, completed_count, completed_minutes)
                KEY (learner, course_code) VALUES (?, ?, RANDOM_UUID(), 'PENDING', 0, NULL, NULL)
                """, learner == null ? "" : learner, code);
        if (learner != null) {
            String sql = completed ? """
                    MERGE INTO learner_completion (learner, course_code, lesson_id)
                    KEY (learner, course_code, lesson_id) VALUES (?, ?, ?)
                    """ : "DELETE FROM learner_completion WHERE learner = ? AND course_code = ? AND lesson_id = ?";
            jdbc.update(sql, learner, code, lessonId);
            return;
        }
        if (completed) {
            jdbc.update("MERGE INTO completed_lesson (course_code, lesson_id) KEY (course_code, lesson_id) VALUES (?, ?)",
                    code, lessonId);
        } else {
            jdbc.update("DELETE FROM completed_lesson WHERE course_code = ? AND lesson_id = ?", code, lessonId);
        }
    }
}
