package io.github.javamastery.exercises.composepostgres.rollout;

import org.springframework.jdbc.core.JdbcTemplate;

record ExpandedCatalog(JdbcTemplate jdbc) {
    record Course(long id, String title, String summary) {}

    void add(long id, String title, String summary) {
        jdbc.update("INSERT INTO release_course (id, title, summary) VALUES (?, ?, ?)",
                id, title, summary);
    }

    Course find(long id) {
        return jdbc.queryForObject("SELECT id, title, summary FROM release_course WHERE id = ?",
                (row, index) -> new Course(row.getLong("id"), row.getString("title"),
                        row.getString("summary")), id);
    }
}
