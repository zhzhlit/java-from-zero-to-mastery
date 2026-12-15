package io.github.javamastery.exercises.packaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Timeout;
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
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarFile;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(40)
@Disabled("配置 exec JAR 打包后启用；使用 verify 执行")
class JarLaunchIT {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String APP = "io/github/javamastery/exercises/servicehealth/ServiceHealthApplication.class";

    @TempDir
    Path tempDir;

    @Test
    void keepsThinJarAndAttachesExecutableArchiveWithoutTestClasses() throws Exception {
        try (var plain = new JarFile(jarPath("service.plain.jar").toFile());
             var executable = new JarFile(jarPath("service.exec.jar").toFile())) {
            assertNotNull(plain.getEntry(APP));
            assertNotNull(executable.getEntry("BOOT-INF/classes/" + APP));
            var manifest = executable.getManifest().getMainAttributes();
            assertEquals("org.springframework.boot.loader.launch.JarLauncher", manifest.getValue("Main-Class"));
            assertEquals("io.github.javamastery.exercises.servicehealth.ServiceHealthApplication", manifest.getValue("Start-Class"));
            assertTrue(executable.stream().anyMatch(entry -> entry.getName().startsWith("BOOT-INF/lib/spring-boot-")));
            assertFalse(executable.stream().anyMatch(entry -> entry.getName().contains("GracefulShutdownTest")
                    || entry.getName().startsWith("BOOT-INF/lib/junit")));
        }
    }

    @Test
    void startsPackagedDefaultsWithHealthButWithoutTestEndpoints() throws Exception {
        try (var child = launch(null, Map.of())) {
            child.awaitReady();
            child.assertTitle("服务健康检查");
            assertEquals(404, child.get("/test/inflight").statusCode());
            assertEquals(404, child.get("/actuator/env").statusCode());
        }
    }

    @Test
    void externalFileOverridesPackagedTitle() throws Exception {
        try (var child = launch("From file", Map.of())) {
            child.awaitReady();
            child.assertTitle("From file");
        }
    }

    @Test
    void environmentOverridesExternalFile() throws Exception {
        try (var child = launch("From file", Map.of("LEARNING_TITLE", "From environment"))) {
            child.awaitReady();
            child.assertTitle("From environment");
        }
    }

    @Test
    void commandLineOverridesEnvironmentAndExternalFile() throws Exception {
        try (var child = launch("From file", Map.of("LEARNING_TITLE", "From environment"), "--learning.title=From CLI")) {
            child.awaitReady();
            child.assertTitle("From CLI");
        }
    }

    @Test
    void invalidExternalTitleFailsStartupInsteadOfSilentlyUsingDefault() throws Exception {
        try (var child = launch(null, Map.of(), "--learning.title= ")) {
            assertTrue(child.process.waitFor(15, TimeUnit.SECONDS), "Invalid configuration must terminate startup");
            assertFalse(child.process.exitValue() == 0);
            assertTrue(Files.readString(child.log).contains("learning.title"));
        }
    }

    private ChildService launch(String fileTitle, Map<String, String> environment, String... arguments) throws Exception {
        Path work = Files.createTempDirectory(tempDir, "launch-");
        if (fileTitle != null) {
            Files.writeString(work.resolve("application.properties"), "learning.title=" + fileTitle + "\n");
        }
        Path port = work.resolve("service.port");
        Path log = work.resolve("service.log");
        String javaName = System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows") ? "java.exe" : "java";
        Path java = Path.of(System.getProperty("java.home"), "bin", javaName);
        var command = new ArrayList<>(List.of(java.toString(), "-Dportfile=" + port, "-jar",
                jarPath("service.exec.jar").toString(), "--server.port=0", "--server.address=127.0.0.1",
                "--context.listener.classes=org.springframework.boot.web.context.WebServerPortFileWriter",
                "--spring.main.banner-mode=off", "--logging.level.root=WARN"));
        command.addAll(List.of(arguments));
        var builder = new ProcessBuilder(command).directory(work.toFile()).redirectErrorStream(true).redirectOutput(log.toFile());
        builder.environment().keySet().removeIf(name -> name.startsWith("SPRING_") || name.startsWith("LEARNING_")
                || name.startsWith("MANAGEMENT_") || name.startsWith("SERVER_") || name.equals("PORTFILE"));
        builder.environment().putAll(environment);
        return new ChildService(builder.start(), port, log);
    }

    private static Path jarPath(String property) {
        return Path.of(System.getProperty(property)).toAbsolutePath();
    }

    static class ChildService implements AutoCloseable {
        final Process process;
        final Path portFile;
        final Path log;
        final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
        private int port;

        ChildService(Process process, Path portFile, Path log) {
            this.process = process;
            this.portFile = portFile;
            this.log = log;
        }

        void awaitReady() {
            await().pollDelay(Duration.ZERO).pollInterval(Duration.ofMillis(50)).atMost(Duration.ofSeconds(15)).until(() -> {
                if (!process.isAlive()) throw new IllegalStateException("Child exited; inspect " + log);
                if (!Files.isRegularFile(portFile) || Files.size(portFile) == 0) return false;
                port = Integer.parseInt(Files.readString(portFile).strip());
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

        void assertTitle(String expected) throws Exception {
            var response = get("/api/courses");
            assertEquals(200, response.statusCode());
            assertEquals(expected, JSON.readTree(response.body()).get(0).path("title").asText());
        }

        @Override
        public void close() throws Exception {
            boolean forced = false;
            try {
                if (process.isAlive()) {
                    process.destroy();
                    if (!process.waitFor(10, TimeUnit.SECONDS)) {
                        forced = true;
                        process.destroyForcibly();
                        if (!process.waitFor(5, TimeUnit.SECONDS)) throw new IllegalStateException("Child did not exit: " + log);
                    }
                }
            } finally {
                http.close();
            }
            if (forced) throw new IllegalStateException("Child required forced cleanup: " + log);
        }
    }
}
