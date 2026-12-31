package io.github.javamastery.exercises.architecture;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Set;
import java.util.UUID;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.architecture.Enrollment.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete Enrollment and JdbcStore first")
class JdbcStoreTest implements StoreContract {
    @Override
    public Store store() {
        return store;
    }

    private final JdbcDataSource source = new JdbcDataSource();
    private final JdbcStore store = new JdbcStore(source);
    private Connection keeper;

    @BeforeEach
    void schema() throws SQLException {
        source.setURL("jdbc:h2:mem:" + UUID.randomUUID());
        keeper = source.getConnection();
        try (var sql = keeper.createStatement()) {
            sql.execute("CREATE TABLE roster(course VARCHAR PRIMARY KEY, capacity INT NOT NULL, revision BIGINT NOT NULL)");
            sql.execute("CREATE TABLE membership(course VARCHAR REFERENCES roster(course), learner VARCHAR(16), PRIMARY KEY(course, learner))");
            sql.execute("INSERT INTO roster VALUES ('A', 1, 0), ('B', 2, 7)");
            sql.execute("INSERT INTO membership VALUES ('B', 'bob')");
        }
    }

    @AfterEach
    void close() throws SQLException {
        keeper.close();
    }

    @Test
    void reusesTheEnrollmentRulesAndPersistsAcrossConnections() {
        var enrollment = new Enrollment(store);
        assertEquals(Result.NOT_FOUND, enrollment.enroll("missing", "alice"));
        assertEquals(Result.ENROLLED, enrollment.enroll("A", "alice"));
        assertEquals(Result.ALREADY_ENROLLED, enrollment.enroll("A", "alice"));
        assertEquals(Result.FULL, enrollment.enroll("A", "bob"));
        assertEquals(Result.ENROLLED, enrollment.enroll("B", "alice"));
        assertEquals(new Roster("B", 2, Set.of("alice", "bob"), 8), new JdbcStore(source).find("B").orElseThrow());
    }

    @Test
    void rejectsStaleWritesFromAnotherAdapter() {
        var other = new JdbcStore(source);
        assertTrue(store.replace(new Roster("A", 1, Set.of("alice"), 1)));
        assertFalse(other.replace(new Roster("A", 1, Set.of("bob"), 1)));
        assertEquals(Set.of("alice"), other.find("A").orElseThrow().learners());
    }

    @Test
    void failedInsertRollsBackBothRevisionAndMembership() {
        var before = store.find("B");
        var error = assertThrows(IllegalStateException.class,
                () -> new Enrollment(store).enroll("B", "x".repeat(17)));
        assertInstanceOf(SQLException.class, error.getCause());
        assertEquals(before, store.find("B"));
    }
}
