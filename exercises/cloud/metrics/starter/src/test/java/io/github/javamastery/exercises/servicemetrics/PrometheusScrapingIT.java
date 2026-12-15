package io.github.javamastery.exercises.servicemetrics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfSystemProperty(named = "prometheus.it.enabled", matches = "true")
@org.junit.jupiter.api.Disabled("Complete the Actuator scrape path and earlier metrics exercise before enabling tests")
class PrometheusScrapingIT {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String COUNT = "learning_course_lookup_seconds_count";
    private static final String UP = "up{job=\"course-service\"}";
    @TempDir(cleanup = CleanupMode.ON_SUCCESS) static Path work;
    private final String project = "java-mastery-prom-it-" + UUID.randomUUID();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
    private boolean attempted;
    private int appPort;
    private int prometheusPort;

    @BeforeAll
    void startIsolatedStack() throws Exception {
        assertEquals("linux", JSON.readTree(ok(false, "version", "--format", "{{json .Server}}")).path("Os").asText());
        ok(true, "version", "--short");
        ok(true, "config", "--quiet");
        attempted = true;
        ok(true, "up", "--build", "--detach");
        appPort = publishedPort("app", "8080/tcp");
        prometheusPort = publishedPort("prometheus", "9090/tcp");
        ok(true, "exec", "-T", "prometheus", "promtool", "check", "config", "/etc/prometheus/prometheus.yml");
        awaitPrometheusReady();
        awaitUp(1);
    }

    @AfterAll
    void removeOnlyOwnResources() throws Exception {
        try {
            if (attempted) {
                try {
                    run(true, "logs", "--no-color");
                } finally {
                    ok(true, "down", "--volumes", "--remove-orphans", "--rmi", "local");
                }
            }
        } finally {
            http.close();
        }
    }

    @Test
    void discoversPrivateManagementTargetWithoutPublishingIt() throws Exception {
        assertEquals("10001", ok(true, "exec", "-T", "app", "id", "-u").strip());
        assertNotEquals("0", ok(true, "exec", "-T", "prometheus", "id", "-u").strip());
        var app = inspect(ok(true, "ps", "--quiet", "app").strip());
        assertFalse(app.path("HostConfig").path("PortBindings").has("9091/tcp"));
        assertTrue(app.path("HostConfig").path("ReadonlyRootfs").asBoolean());
        assertEquals(404, get(appPort, "/actuator/prometheus").statusCode());
        var targets = prometheus("/api/v1/targets").path("data").path("activeTargets");
        assertEquals(1, targets.size());
        assertEquals("http://app:9091/actuator/prometheus", targets.get(0).path("scrapeUrl").asText());
        assertEquals("up", targets.get(0).path("health").asText());
        assertEquals("", targets.get(0).path("lastError").asText());
    }

    @Test
    void queriesScrapedCountsRatesAndRangeSamples() throws Exception {
        String selector = COUNT + "{job=\"course-service\",outcome=\"found\"}";
        double before = vectorValue(query(selector));
        for (int index = 0; index < 10; index++) assertEquals(200, get(appPort, "/api/courses/1").statusCode());
        waitFor().untilAsserted(() -> assertTrue(vectorValue(query(selector)) >= before + 10));
        waitFor().untilAsserted(() -> assertTrue(vectorValue(query("rate(" + selector + "[30s])")) > 0));
        waitFor().untilAsserted(() -> {
            long end = Instant.now().getEpochSecond();
            var response = prometheus("/api/v1/query_range?query=" + encode(selector)
                    + "&start=" + (end - 30) + "&end=" + end + "&step=2");
            assertEquals("matrix", response.path("data").path("resultType").asText());
            var series = response.path("data").path("result");
            assertEquals(1, series.size());
            assertTrue(series.get(0).path("values").size() >= 2);
        });
    }

    @Test
    void storedLabelsKeepOutcomesAndHttpPathsBounded() throws Exception {
        assertEquals(200, get(appPort, "/api/courses/1?user=private-user").statusCode());
        assertEquals(200, get(appPort, "/api/courses/2").statusCode());
        assertEquals(404, get(appPort, "/api/courses/987654321").statusCode());
        var series = query(COUNT + "{job=\"course-service\"}");
        assertEquals(2, series.size());
        var outcomes = new HashSet<String>();
        for (var sample : series) {
            var labels = sample.path("metric");
            outcomes.add(labels.path("outcome").asText());
            assertFalse(labels.has("id"));
            assertFalse(labels.has("user"));
            assertFalse(labels.has("title"));
        }
        assertEquals(java.util.Set.of("found", "missing"), outcomes);
        waitFor().untilAsserted(() -> {
            var requests = query("http_server_requests_seconds_count{job=\"course-service\",status=\"200\",uri=~\"/api/courses/.*\"}");
            assertEquals(1, requests.size());
            assertEquals("/api/courses/{id}", requests.get(0).path("metric").path("uri").asText());
            assertFalse(requests.get(0).path("metric").toString().contains("private-user"));
            assertTrue(Double.parseDouble(requests.get(0).path("value").get(1).asText()) >= 2);
        });
    }

    @Test
    void targetOutageProducesZeroUpWhilePrometheusStaysReadyAndRecovers() throws Exception {
        try {
            ok(true, "stop", "app");
            awaitUp(0);
            assertEquals(200, get(prometheusPort, "/-/ready").statusCode());
        } finally {
            ok(true, "start", "app");
            // Docker can assign a new ephemeral host port when a stopped container starts.
            appPort = publishedPort("app", "8080/tcp");
            awaitUp(1);
        }
        assertEquals(200, get(appPort, "/api/courses/1").statusCode());
    }

    @Test
    void replacingPrometheusContainerKeepsHistoricalSamples() throws Exception {
        awaitUp(1);
        var prior = query(UP).get(0).path("value");
        String time = prior.get(0).asText();
        assertEquals("1", prior.get(1).asText());
        ok(true, "up", "--detach", "--force-recreate", "--no-deps", "prometheus");
        prometheusPort = publishedPort("prometheus", "9090/tcp");
        awaitPrometheusReady();
        var history = prometheus("/api/v1/query?query=" + encode(UP) + "&time=" + time).path("data").path("result");
        assertEquals(1, vectorValue(history));
        assertEquals(time, history.get(0).path("value").get(0).asText());
        awaitUp(1);
    }

    @Test
    void validatesAlertRulesWithDeterministicPromtoolFixtures() throws Exception {
        ok(true, "exec", "-T", "prometheus", "promtool", "check", "rules", "/etc/prometheus/alerts.yml");
        try (var input = getClass().getResourceAsStream("/prometheus/alerts.test.yml")) {
            assertNotNull(input);
            // Docker cp rejects a read-only rootfs. Write to the mounted tmpfs as the container user.
            ok(true, "exec", "-T", "prometheus", "sh", "-c",
                    "printf '%s' \"$1\" > /tmp/alerts.test.yml", "sh",
                    new String(input.readAllBytes(), StandardCharsets.UTF_8));
        }
        ok(true, "exec", "-T", "prometheus", "promtool", "test", "rules", "/tmp/alerts.test.yml");
    }

    @Test
    void persistentScrapeFailureGoesPendingThenFiringAndResolves() throws Exception {
        awaitUp(1);
        awaitNoAlerts();
        try {
            ok(true, "stop", "app");
            awaitUp(0);
            awaitAlertState("pending");
            awaitAlertState("firing");
        } finally {
            ok(true, "start", "app");
            appPort = publishedPort("app", "8080/tcp");
            awaitUp(1);
            awaitNoAlerts();
        }
    }

    @Test
    void businessNotFoundDoesNotTriggerScrapeFailureAlert() throws Exception {
        awaitUp(1);
        awaitNoAlerts();
        assertEquals(404, get(appPort, "/api/courses/987654321").statusCode());
        waitFor().during(Duration.ofSeconds(6)).atMost(Duration.ofSeconds(12)).untilAsserted(() -> {
            assertEquals(1, vectorValue(query(UP)));
            assertTrue(alerts().isEmpty());
        });
    }

    private JsonNode alerts() throws Exception {
        var alerts = prometheus("/api/v1/alerts").path("data").path("alerts");
        assertTrue(alerts.isArray(), alerts.toString());
        return alerts;
    }

    private void awaitNoAlerts() {
        waitFor().untilAsserted(() -> assertTrue(alerts().isEmpty()));
    }

    private void awaitAlertState(String state) {
        waitFor().untilAsserted(() -> {
            var alerts = alerts();
            assertEquals(1, alerts.size(), alerts.toString());
            var alert = alerts.get(0);
            assertEquals("CourseServiceDown", alert.path("labels").path("alertname").asText());
            assertEquals("course-service", alert.path("labels").path("job").asText());
            assertEquals("app:9091", alert.path("labels").path("instance").asText());
            assertEquals("warning", alert.path("labels").path("severity").asText());
            assertEquals(state, alert.path("state").asText());
            assertEquals("Prometheus cannot scrape app:9091.", alert.path("annotations").path("description").asText());
        });
    }

    private org.awaitility.core.ConditionFactory waitFor() {
        return await().pollInterval(Duration.ofMillis(200)).atMost(Duration.ofSeconds(40))
                .ignoreExceptionsMatching(error -> error instanceof IOException);
    }

    private void awaitPrometheusReady() {
        waitFor().untilAsserted(() -> assertEquals(200, get(prometheusPort, "/-/ready").statusCode()));
    }

    private void awaitUp(double value) {
        waitFor().untilAsserted(() -> assertEquals(value, vectorValue(query(UP))));
    }

    private double vectorValue(JsonNode series) {
        assertEquals(1, series.size(), series.toString());
        return Double.parseDouble(series.get(0).path("value").get(1).asText());
    }

    private JsonNode query(String expression) throws Exception {
        var response = prometheus("/api/v1/query?query=" + encode(expression));
        assertEquals("vector", response.path("data").path("resultType").asText());
        return response.path("data").path("result");
    }

    private JsonNode prometheus(String path) throws Exception {
        var response = get(prometheusPort, path);
        assertEquals(200, response.statusCode(), response.body());
        var json = JSON.readTree(response.body());
        assertEquals("success", json.path("status").asText(), response.body());
        return json;
    }

    private String encode(String expression) {
        return URLEncoder.encode(expression, StandardCharsets.UTF_8);
    }

    private HttpResponse<String> get(int port, String path) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(4)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private int publishedPort(String service, String port) throws Exception {
        var binding = inspect(ok(true, "ps", "--quiet", service).strip())
                .path("NetworkSettings").path("Ports").path(port).get(0);
        assertNotNull(binding);
        assertEquals("127.0.0.1", binding.path("HostIp").asText());
        return Integer.parseInt(binding.path("HostPort").asText());
    }

    private JsonNode inspect(String container) throws Exception {
        return JSON.readTree(ok(false, "container", "inspect", container)).get(0);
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
                    Path.of(System.getProperty("prometheus.context"), "compose.yml").toString()));
        }
        command.addAll(List.of(args));
        Path out = Files.createTempFile(work, "prometheus-", ".out");
        Path err = Files.createTempFile(work, "prometheus-", ".err");
        var builder = new ProcessBuilder(command).redirectOutput(out.toFile()).redirectError(err.toFile());
        builder.environment().putAll(Map.of("LEARNING_HTTP_PORT", "0", "LEARNING_PROMETHEUS_PORT", "0"));
        var process = builder.start();
        if (!process.waitFor(5, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            if (!process.waitFor(5, TimeUnit.SECONDS)) throw new IllegalStateException("Docker CLI did not terminate");
            throw new IllegalStateException("Docker CLI timed out; inspect " + err);
        }
        return new Result(process.exitValue(), Files.readString(out), Files.readString(err));
    }
}
