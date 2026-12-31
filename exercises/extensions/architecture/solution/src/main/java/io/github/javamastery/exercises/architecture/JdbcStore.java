package io.github.javamastery.exercises.architecture;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Optional;
import javax.sql.DataSource;

import static io.github.javamastery.exercises.architecture.Enrollment.Roster;

public final class JdbcStore implements Enrollment.Store {
    private final DataSource source;

    public JdbcStore(DataSource source) {
        this.source = source;
    }

    @Override
    public Optional<Roster> find(String course) {
        String sql = """
                SELECT r.capacity, r.revision, m.learner FROM roster r
                LEFT JOIN membership m ON r.course = m.course WHERE r.course = ?
                """;
        try (var connection = source.getConnection(); var query = connection.prepareStatement(sql)) {
            query.setString(1, course);
            try (var rows = query.executeQuery()) {
                if (!rows.next()) return Optional.empty();
                int capacity = rows.getInt("capacity");
                long version = rows.getLong("revision");
                var learners = new HashSet<String>();
                do {
                    String learner = rows.getString("learner");
                    if (learner != null) learners.add(learner);
                } while (rows.next());
                return Optional.of(new Roster(course, capacity, learners, version));
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("Cannot read roster", failure);
        }
    }

    @Override
    public boolean replace(Roster next) {
        try (var connection = source.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (!update(connection, next)) {
                    connection.rollback();
                    return false;
                }
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollback) {
                    failure.addSuppressed(rollback);
                }
                throw failure;
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("Cannot save roster", failure);
        }
    }

    private boolean update(Connection connection, Roster next) throws SQLException {
        // Claim this revision before touching membership so a stale writer cannot erase the winner.
        String sql = "UPDATE roster SET capacity=?, revision=? WHERE course=? AND revision=?";
        try (var update = connection.prepareStatement(sql)) {
            update.setInt(1, next.capacity());
            update.setLong(2, next.version());
            update.setString(3, next.course());
            update.setLong(4, next.version() - 1);
            if (update.executeUpdate() == 0) return false;
        }
        try (var delete = connection.prepareStatement("DELETE FROM membership WHERE course=?")) {
            delete.setString(1, next.course());
            delete.executeUpdate();
        }
        try (var insert = connection.prepareStatement("INSERT INTO membership(course, learner) VALUES (?, ?)")) {
            for (String learner : next.learners()) {
                insert.setString(1, next.course());
                insert.setString(2, learner);
                insert.addBatch();
            }
            insert.executeBatch();
        }
        return true;
    }
}
