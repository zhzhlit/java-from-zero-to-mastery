package io.github.javamastery.exercises.packaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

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
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.StreamSupport;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfSystemProperty(named = "container.it.enabled", matches = "true")
@Timeout(60)
@Disabled("完成非 root Dockerfile 并检查运行约束后启用")
class ContainerImageIT {
    private static final ObjectMapper JSON = new ObjectMapper();

    @TempDir(cleanup = CleanupMode.ON_SUCCESS)
    static Path work;

    private DockerCli docker;
    private String image;
    private final String revision = UUID.randomUUID().toString().replace("-", "");
    private boolean imageBuilt;

    @BeforeAll
    void buildImageWithRequiredEngine() throws Exception {
        docker = new DockerCli(work);
        assertEquals("linux", JSON.readTree(docker.ok("version", "--format", "{{json .Server}}")).path("Os").asText());
        image = "java-mastery-service-it:" + UUID.randomUUID();
        docker.ok(Duration.ofMinutes(5), "build", "--progress=plain", "--label", "io.github.javamastery.test=container-it",
                "--build-arg", "VCS_REF=" + revision,
                "--tag", image, System.getProperty("service.container.context"));
        imageBuilt = true;
    }

    @AfterAll
    void removeOnlyOwnImageTag() throws Exception {
        if (imageBuilt) docker.ok("image", "rm", image);
    }

    @Test
    @org.junit.jupiter.api.Disabled("Complete image labels before enabling archive delivery test")
    void archiveRestoresSameImageAndSourceRevision() throws Exception {
        var original = JSON.readTree(docker.ok("image", "inspect", image)).get(0);
        var labels = original.path("Config").path("Labels");
        assertEquals(revision, labels.path("org.opencontainers.image.revision").asText());
        assertEquals("https://github.com/zhzhlit/java-from-zero-to-mastery",
                labels.path("org.opencontainers.image.source").asText());
        Path archive = work.resolve("service-image.tar");
        docker.ok("image", "save", "--output", archive.toString(), image);
        assertTrue(Files.size(archive) > 0);
        docker.ok("image", "rm", image);
        docker.ok("image", "load", "--input", archive.toString());
        var restored = JSON.readTree(docker.ok("image", "inspect", image)).get(0);
        assertEquals(original.path("Id").asText(), restored.path("Id").asText());
        try (var container = new RunningContainer("Delivered image")) {
            container.awaitReady();
            assertEquals(200, container.get("/api/courses").statusCode());
            assertEquals("10001", docker.ok("exec", container.name, "id", "-u").strip());
        }
    }

    @Test
    void runsJavaAsNonRootAndServesExternalConfiguration() throws Exception {
        try (var container = new RunningContainer("Container title")) {
            container.awaitReady();
            assertEquals("10001", docker.ok("exec", container.name, "id", "-u").strip());
            assertEquals("java", docker.ok("exec", container.name, "cat", "/proc/1/comm").strip());
            assertEquals("10001:10001", container.inspect().path("Config").path("User").asText());
            var response = container.get("/api/courses");
            assertEquals(200, response.statusCode());
            assertEquals("Container title", JSON.readTree(response.body()).get(0).path("title").asText());
            assertEquals(404, container.get("/test/inflight").statusCode());
            assertEquals(404, container.get("/actuator/env").statusCode());
        }
    }

    @Test
    void usesReadOnlyRootWithBoundedWritableTempAndReducedPrivileges() throws Exception {
        try (var container = new RunningContainer("Restricted runtime")) {
            container.awaitReady();
            var host = container.inspect().path("HostConfig");
            assertTrue(host.path("ReadonlyRootfs").asBoolean());
            assertEquals(512 * 1024 * 1024L, host.path("Memory").asLong());
            assertTrue(host.path("Tmpfs").has("/tmp"));
            assertTrue(StreamSupport.stream(host.path("CapDrop").spliterator(), false)
                    .anyMatch(value -> value.asText().equals("ALL")));
            assertTrue(StreamSupport.stream(host.path("SecurityOpt").spliterator(), false)
                    .anyMatch(value -> value.asText().equals("no-new-privileges")));
            docker.ok("exec", container.name, "touch", "/tmp/write-probe");
            assertNotEquals(0, docker.run(Duration.ofSeconds(30), "exec", container.name,
                    "touch", "/app/write-probe").code());
        }
    }

    @Test
    void stopDeliversSignalToJvmAndCompletesGracefulShutdown() throws Exception {
        try (var container = new RunningContainer("Stop sample")) {
            container.awaitReady();
            assertEquals("SIGTERM", container.inspect().path("Config").path("StopSignal").asText());
            docker.ok("stop", "--time", "10", container.name);
            var state = container.inspect().path("State");
            assertFalse(state.path("Running").asBoolean());
            assertFalse(state.path("OOMKilled").asBoolean());
            int exit = state.path("ExitCode").asInt();
            assertTrue(exit == 0 || exit == 143, "Unexpected exit code: " + exit);
            assertTrue(docker.ok("logs", container.name).contains("Graceful shutdown complete"));
        }
    }

    class RunningContainer implements AutoCloseable {
        final String name = "java-mastery-it-" + UUID.randomUUID();
        final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
        private int port;

        RunningContainer(String title) throws Exception {
            try {
                docker.ok("run", "--detach", "--name", name, "--label", "io.github.javamastery.test=container-it",
                        "--read-only", "--tmpfs", "/tmp:rw,nosuid,nodev,size=64m", "--cap-drop", "ALL",
                        "--security-opt", "no-new-privileges", "--memory", "512m", "--cpus", "1",
                        "--pids-limit", "128", "--publish", "127.0.0.1::8080", "--env", "LEARNING_TITLE=" + title, image);
                var binding = inspect().path("NetworkSettings").path("Ports").path("8080/tcp").get(0);
                assertEquals("127.0.0.1", binding.path("HostIp").asText());
                port = Integer.parseInt(binding.path("HostPort").asText());
            } catch (Exception | AssertionError failure) {
                docker.run(Duration.ofSeconds(30), "rm", "--force", name);
                http.close();
                throw failure;
            }
        }

        JsonNode inspect() throws Exception {
            return JSON.readTree(docker.ok("container", "inspect", name)).get(0);
        }

        void awaitReady() {
            await().pollDelay(Duration.ZERO).pollInterval(Duration.ofMillis(100)).atMost(Duration.ofSeconds(25)).until(() -> {
                try {
                    var response = get("/actuator/health/readiness");
                    return response.statusCode() == 200 && JSON.readTree(response.body()).path("status").asText().equals("UP");
                } catch (IOException starting) {
                    return false;
                }
            });
        }

        HttpResponse<String> get(String path) throws IOException, InterruptedException {
            return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                    .timeout(Duration.ofSeconds(2)).GET().build(), HttpResponse.BodyHandlers.ofString());
        }

        @Override
        public void close() throws Exception {
            try {
                if (inspect().path("State").path("Running").asBoolean()) docker.ok("stop", "--time", "10", name);
            } finally {
                var result = docker.run(Duration.ofSeconds(30), "rm", "--force", name);
                http.close();
                assertEquals(0, result.code(), result.stderr());
            }
        }
    }

    record Result(int code, String stdout, String stderr) {
    }

    static class DockerCli {
        private final Path directory;

        DockerCli(Path directory) {
            this.directory = directory;
        }

        String ok(String... args) throws Exception {
            return ok(Duration.ofSeconds(30), args);
        }

        String ok(Duration timeout, String... args) throws Exception {
            var result = run(timeout, args);
            assertEquals(0, result.code(), () -> String.join(" ", args) + "\n" + result.stdout() + "\n" + result.stderr());
            return result.stdout();
        }

        Result run(Duration timeout, String... args) throws Exception {
            Path output = Files.createTempFile(directory, "docker-", ".out");
            Path error = Files.createTempFile(directory, "docker-", ".err");
            var command = new ArrayList<>(List.of("docker"));
            command.addAll(List.of(args));
            var process = new ProcessBuilder(command).redirectOutput(output.toFile()).redirectError(error.toFile()).start();
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                if (!process.waitFor(5, TimeUnit.SECONDS)) throw new IllegalStateException("Docker CLI did not terminate");
                throw new IllegalStateException("Docker CLI timed out; inspect " + error);
            }
            return new Result(process.exitValue(), Files.readString(output), Files.readString(error));
        }
    }
}
