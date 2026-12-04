package io.github.javamastery.exercises.composepostgres;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CourseRepository {
    private final JdbcTemplate jdbc;

    public CourseRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Course> findAll() {
        return List.copyOf(jdbc.query("SELECT id, title FROM course ORDER BY id",
                (row, index) -> new Course(row.getLong("id"), row.getString("title"))));
    }
}
