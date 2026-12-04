package io.github.javamastery.exercises.composepostgres;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:compose;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.sql.init.mode=always", "spring.sql.init.schema-locations=classpath:test-schema.sql"})
@org.junit.jupiter.api.Disabled("Complete the starter exercise before enabling tests")
class CourseTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired CourseRepository repository;
    @Autowired TestRestTemplate http;

    @BeforeEach
    void seed() {
        jdbc.update("DELETE FROM course");
        jdbc.update("INSERT INTO course(id, title) VALUES(2, 'Storage'), (1, 'Compose')");
    }

    @Test
    void listsOrderedCoursesOverHttp() {
        var response = http.getForEntity("/api/courses", Course[].class);
        assertEquals(200, response.getStatusCode().value());
        assertArrayEquals(new Course[]{new Course(1, "Compose"), new Course(2, "Storage")}, response.getBody());
    }

    @Test
    void returnsImmutableSnapshot() {
        List<Course> snapshot = repository.findAll();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(new Course(3, "Other")));
        jdbc.update("INSERT INTO course VALUES(3, 'Other')");
        assertEquals(2, snapshot.size());
        assertEquals(3, repository.findAll().size());
    }

    @Test
    void emptyDatabaseReturnsEmptyArray() {
        jdbc.update("DELETE FROM course");
        assertArrayEquals(new Course[0], http.getForObject("/api/courses", Course[].class));
    }

    @Test
    void databaseEnforcesConstraints() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("INSERT INTO course VALUES(1, 'Duplicate')"));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("INSERT INTO course VALUES(3, NULL)"));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("INSERT INTO course VALUES(3, ?)", "x".repeat(201)));
    }

    @Test
    void probesHideDetails() {
        for (String probe : List.of("liveness", "readiness")) {
            var response = http.getForEntity("/actuator/health/" + probe, String.class);
            assertEquals(200, response.getStatusCode().value());
            assertEquals("{\"status\":\"UP\"}", response.getBody());
        }
    }

    @Test
    void sensitiveEndpointsAreNotExposed() {
        for (String endpoint : List.of("env", "heapdump", "configprops")) {
            assertEquals(404, http.getForEntity("/actuator/" + endpoint, String.class).getStatusCode().value());
        }
    }
}
