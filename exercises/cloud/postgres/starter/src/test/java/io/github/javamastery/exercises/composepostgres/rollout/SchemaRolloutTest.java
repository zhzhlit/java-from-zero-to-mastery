package io.github.javamastery.exercises.composepostgres.rollout;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Disabled("Complete V2 and ExpandedCatalog before running the rollout lab")
class SchemaRolloutTest {
    private final JdbcDataSource dataSource = new JdbcDataSource();
    private Connection anchor;
    private LegacyCatalog oldApp;
    private ExpandedCatalog newApp;

    @BeforeEach
    void setUp() throws SQLException {
        dataSource.setURL("jdbc:h2:mem:rollout_" + UUID.randomUUID());
        dataSource.setUser("sa");
        // Keep this isolated database alive only for the duration of the test.
        anchor = dataSource.getConnection();
        var jdbc = new JdbcTemplate(dataSource);
        oldApp = new LegacyCatalog(jdbc);
        newApp = new ExpandedCatalog(jdbc);
    }

    @AfterEach
    void releaseDatabase() throws SQLException {
        if (anchor != null) {
            anchor.close();
        }
    }

    @Test
    void expansionPreservesLegacyRowsAndWrites() {
        assertEquals(1, migrator("1").migrate().migrationsExecuted);
        oldApp.add(1, "Existing course", "LEGACY");

        assertEquals(1, migrator("2").migrate().migrationsExecuted);
        assertEquals(new LegacyCatalog.Course(1, "Existing course", "LEGACY"), oldApp.find(1));
        assertEquals(new ExpandedCatalog.Course(1, "Existing course", null), newApp.find(1));

        oldApp.add(2, "Written during rollout", "LEGACY");
        assertEquals(new ExpandedCatalog.Course(2, "Written during rollout", null), newApp.find(2));
    }

    @Test
    void applicationRollbackKeepsTheExpandedSchemaAndNewData() {
        migrator("1").migrate();
        migrator("2").migrate();
        newApp.add(1, "Published by new app", "Keep this summary");

        assertEquals(new LegacyCatalog.Course(1, "Published by new app", "GENERAL"), oldApp.find(1));
        assertEquals(1, oldApp.rename(1, "Edited during rollback"));

        var expanded = migrator("2");
        assertEquals("2", expanded.info().current().getVersion().getVersion());
        assertEquals(0, expanded.migrate().migrationsExecuted);
        assertEquals(new ExpandedCatalog.Course(1, "Edited during rollback", "Keep this summary"), newApp.find(1));
    }

    @Test
    void contractionMakesTheLegacySqlIncompatibleButPreservesNewData() {
        migrator("2").migrate();
        newApp.add(1, "Published course", "Survives contract");

        assertEquals(1, migrator("3").migrate().migrationsExecuted);
        var oldRead = assertThrows(BadSqlGrammarException.class, () -> oldApp.find(1));
        var oldWrite = assertThrows(BadSqlGrammarException.class, () -> oldApp.add(2, "Old writer", "LEGACY"));
        assertEquals("42S22", oldRead.getSQLException().getSQLState());
        assertEquals("42S22", oldWrite.getSQLException().getSQLState());

        newApp.add(2, "New writer", "Still works");
        assertEquals(new ExpandedCatalog.Course(1, "Published course", "Survives contract"), newApp.find(1));
        assertEquals(new ExpandedCatalog.Course(2, "New writer", "Still works"), newApp.find(2));
    }

    private Flyway migrator(String target) {
        return Flyway.configure().dataSource(dataSource).locations("classpath:db/schema-rollout")
                .cleanDisabled(true).target(target).load();
    }
}
