package io.github.javamastery.exercises.composepostgres;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete V2 before enabling migration tests")
class CourseMigrationTest {
    @TempDir Path work;

    private String database() throws Exception {
        String url = "jdbc:h2:mem:migration_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        try (var connection = DriverManager.getConnection(url, "sa", ""); var statement = connection.createStatement()) {
            statement.executeUpdate("CREATE ROLE course_reader");
        }
        return url;
    }

    private Flyway flyway(String url) {
        return Flyway.configure().dataSource(url, "sa", "").cleanDisabled(true).load();
    }

    private String query(String url, String sql) throws Exception {
        try (var connection = DriverManager.getConnection(url, "sa", "");
             var statement = connection.createStatement(); var rows = statement.executeQuery(sql)) {
            assertTrue(rows.next());
            return rows.getString(1);
        }
    }

    @Test
    void freshDatabaseGetsBothVersions() throws Exception {
        String url = database();
        assertEquals(2, flyway(url).migrate().migrationsExecuted);
        assertEquals("BEGINNER", query(url, "SELECT level FROM course WHERE id = 1"));
        assertEquals("2", query(url, "SELECT COUNT(*) FROM course"));
    }

    @Test
    void upgradePreservesExistingRows() throws Exception {
        String url = database();
        Flyway.configure().dataSource(url, "sa", "").target("1").load().migrate();
        try (var connection = DriverManager.getConnection(url, "sa", ""); var statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO course VALUES(91, 'Existing course')");
        }
        assertEquals(1, flyway(url).migrate().migrationsExecuted);
        assertEquals("Existing course", query(url, "SELECT title FROM course WHERE id = 91"));
        assertEquals("BEGINNER", query(url, "SELECT level FROM course WHERE id = 91"));
    }

    @Test
    void repeatedMigrationDoesNotDuplicateSeedRows() throws Exception {
        String url = database();
        var migration = flyway(url);
        migration.migrate();
        assertEquals(0, migration.migrate().migrationsExecuted);
        assertEquals("2", query(url, "SELECT COUNT(*) FROM course"));
    }

    @Test
    void changedAppliedScriptFailsValidation() throws Exception {
        String url = database();
        for (String name : new String[]{"V1__create_courses.sql", "V2__add_course_level.sql"}) {
            try (var input = getClass().getResourceAsStream("/db/migration/" + name)) {
                assertNotNull(input);
                Files.copy(input, work.resolve(name));
            }
        }
        var migration = Flyway.configure().dataSource(url, "sa", "").locations("filesystem:" + work).load();
        migration.migrate();
        Path v1 = work.resolve("V1__create_courses.sql");
        Files.writeString(v1, Files.readString(v1).replace("Compose basics", "Changed title"));
        assertThrows(FlywayException.class, migration::validate);
        assertEquals("Compose basics", query(url, "SELECT title FROM course WHERE id = 1"));
    }

    @Test
    void nonemptyUntrackedSchemaRequiresExplicitBaseline() throws Exception {
        String url = database();
        try (var connection = DriverManager.getConnection(url, "sa", ""); var statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE course(id BIGINT PRIMARY KEY, title VARCHAR(200) NOT NULL)");
            statement.executeUpdate("INSERT INTO course VALUES(91, 'Legacy course')");
        }
        assertThrows(FlywayException.class, () -> flyway(url).migrate());
        var migration = Flyway.configure().dataSource(url, "sa", "").baselineOnMigrate(true).baselineVersion("1").load();
        assertEquals(1, migration.migrate().migrationsExecuted);
        assertEquals("Legacy course", query(url, "SELECT title FROM course WHERE id = 91"));
        assertEquals("BEGINNER", query(url, "SELECT level FROM course WHERE id = 91"));
    }

    @Test
    void cleanIsDisabled() throws Exception {
        var migration = flyway(database());
        assertThrows(FlywayException.class, migration::clean);
    }
}
