package io.github.javamastery.exercises.composepostgres.rollout;

import org.springframework.jdbc.core.JdbcTemplate;

record LegacyCatalog(JdbcTemplate jdbc) {
    record Course(long id, String title, String legacyTrack) {}

    void add(long id, String title, String legacyTrack) {
        jdbc.update("INSERT INTO release_course (id, title, legacy_track) VALUES (?, ?, ?)",
                id, title, legacyTrack);
    }

    Course find(long id) {
        return jdbc.queryForObject("SELECT id, title, legacy_track FROM release_course WHERE id = ?",
                (row, index) -> new Course(row.getLong("id"), row.getString("title"),
                        row.getString("legacy_track")), id);
    }

    int rename(long id, String title) {
        return jdbc.update("UPDATE release_course SET title = ? WHERE id = ?", title, id);
    }
}
