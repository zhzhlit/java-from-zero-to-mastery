package io.github.javamastery.exercises.composepostgres.rollout;

import org.springframework.jdbc.core.JdbcTemplate;

record ExpandedCatalog(JdbcTemplate jdbc) {
    record Course(long id, String title, String summary) {}

    void add(long id, String title, String summary) {
        throw new UnsupportedOperationException("Implement the expanded insert");
    }

    Course find(long id) {
        throw new UnsupportedOperationException("Implement the expanded query");
    }
}
