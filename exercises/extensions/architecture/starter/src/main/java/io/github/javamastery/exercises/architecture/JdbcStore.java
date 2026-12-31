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
        throw new UnsupportedOperationException("Read the roster and optional members in one query");
    }

    @Override
    public boolean replace(Roster next) {
        throw new UnsupportedOperationException("Update the revision and membership in one transaction");
    }
}
