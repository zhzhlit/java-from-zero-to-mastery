package io.github.javamastery.exercises.composepostgres;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfSystemProperty(named = "compose.it.enabled", matches = "true")
@org.junit.jupiter.api.Disabled("Complete the starter exercise before enabling tests")
class ComposePostgresIT {
    private static final ObjectMapper JSON = new ObjectMapper();
    @TempDir(cleanup = CleanupMode.ON_SUCCESS) static Path work;
    private final String project = "java-mastery-pg-it-" + UUID.randomUUID();
    private final Map<String, String> environment = Map.of(
            "POSTGRES_PASSWORD", UUID.randomUUID().toString(),
            "LEARNING_DB_PASSWORD", UUID.randomUUID().toString(), "LEARNING_HTTP_PORT", "0");
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
    private boolean attempted;
    private int port;
    private String app;

    @BeforeAll
    void startIsolatedStack() throws Exception {
        assertEquals("linux", JSON.readTree(ok(false, "version", "--format", "{{json .Server}}")).path("Os").asText());
        ok(true, "version", "--short");
        ok(true, "config", "--quiet");
        attempted = true;
        ok(true, "up", "--build", "--detach", "--wait", "--wait-timeout", "90");
        app = ok(true, "ps", "--quiet", "app").strip();
        var binding = inspect(app).path("NetworkSettings").path("Ports").path("8080/tcp").get(0);
        assertEquals("127.0.0.1", binding.path("HostIp").asText());
        port = Integer.parseInt(binding.path("HostPort").asText());
        awaitReady();
    }

    @AfterAll
    void removeOnlyOwnProject() throws Exception {
        try {
            if (attempted) {
                run(true, "logs", "--no-color");
                ok(true, "down", "--volumes", "--remove-orphans", "--rmi", "local");
            }
        } finally {
            http.close();
        }
    }

    @Test
    void servesPostgresRowsAsNonRootWithReadOnlyDatabaseRole() throws Exception {
        assertEquals("10001", ok(true, "exec", "-T", "app", "id", "-u").strip());
        assertEquals("10001:10001", inspect(app).path("Config").path("User").asText());
        var db = inspect(ok(true, "ps", "--quiet", "db").strip());
        assertTrue(db.path("HostConfig").path("PortBindings").isEmpty());
        var response = get("/api/courses");
        assertEquals(200, response.statusCode());
        var rows = JSON.readTree(response.body());
        assertEquals(1, rows.get(0).path("id").asLong());
        assertEquals("Compose basics", rows.get(0).path("title").asText());
        var denied = run(true, "exec", "-T", "db", "psql", "-U", "learning", "-d", "learning",
                "-v", "ON_ERROR_STOP=1", "-c", "SET ROLE course_reader; INSERT INTO course VALUES(77, 'Denied')");
        assertNotEquals(0, denied.code());
        assertTrue(denied.stderr().contains("permission denied"));
    }

    @Test
    void databaseOutageChangesReadinessButNotLivenessAndRecovers() throws Exception {
        try {
            ok(true, "stop", "db");
            await().atMost(Duration.ofSeconds(30)).until(() -> get("/actuator/health/readiness").statusCode() == 503);
            assertEquals(200, get("/actuator/health/liveness").statusCode());
        } finally {
            ok(true, "start", "db");
            awaitReady();
        }
        assertEquals(200, get("/api/courses").statusCode());
    }

    @Test
    void recreatedDatabaseContainerKeepsNamedVolumeData() throws Exception {
        sql("INSERT INTO course VALUES(99, 'Persistent row')");
        try {
            ok(true, "up", "--detach", "--force-recreate", "--no-deps", "--wait", "--wait-timeout", "90", "db");
            awaitReady();
            var rows = JSON.readTree(get("/api/courses").body());
            boolean found = false;
            for (JsonNode row : rows) {
                if (row.path("id").asLong() == 99 && row.path("title").asText().equals("Persistent row")) found = true;
            }
            assertTrue(found, "Named volume must survive container recreation");
        } finally {
            sql("DELETE FROM course WHERE id = 99");
        }
    }

    private void sql(String statement) throws Exception {
        ok(true, "exec", "-T", "db", "psql", "-U", "learning", "-d", "learning",
                "-v", "ON_ERROR_STOP=1", "-c", statement);
    }

    private JsonNode inspect(String container) throws Exception {
        return JSON.readTree(ok(false, "container", "inspect", container)).get(0);
    }

    private void awaitReady() {
        await().pollInterval(Duration.ofMillis(200)).atMost(Duration.ofSeconds(40)).until(() -> {
            try {
                var response = get("/actuator/health/readiness");
                return response.statusCode() == 200 && JSON.readTree(response.body()).path("status").asText().equals("UP");
            } catch (IOException starting) {
                return false;
            }
        });
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(4)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private String ok(boolean compose, String... args) throws Exception {
        var result = run(compose, args);
        assertEquals(0, result.code(), () -> String.join(" ", args) + "\n" + result.stdout() + "\n" + result.stderr());
        return result.stdout();
    }

    record Result(int code, String stdout, String stderr) {
    }

    private Result run(boolean compose, String... args) throws Exception {
        var command = new ArrayList<>(List.of("docker"));
        if (compose) {
            command.addAll(List.of("compose", "--project-name", project, "--file",
                    Path.of(System.getProperty("compose.context"), "compose.yml").toString()));
        }
        command.addAll(List.of(args));
        Path out = Files.createTempFile(work, "compose-", ".out");
        Path err = Files.createTempFile(work, "compose-", ".err");
        var builder = new ProcessBuilder(command).redirectOutput(out.toFile()).redirectError(err.toFile());
        builder.environment().putAll(environment);
        var process = builder.start();
        if (!process.waitFor(5, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            if (!process.waitFor(5, TimeUnit.SECONDS)) throw new IllegalStateException("Docker CLI did not terminate");
            throw new IllegalStateException("Docker CLI timed out; inspect " + err);
        }
        return new Result(process.exitValue(), Files.readString(out), Files.readString(err));
    }
}
