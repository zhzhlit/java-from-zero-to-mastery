package io.github.javamastery.exercises.shutdown;

import io.github.javamastery.exercises.servicehealth.ServiceHealthApplication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.availability.AvailabilityChangeEvent;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(25)
@Disabled("配置优雅停机与每阶段等待预算后启用")
class GracefulShutdownTest {
    @Test
    void closesIdleContextAndPublishesRefusingTraffic() throws Exception {
        try (var service = new RunningService()) {
            assertEquals("graceful", service.context.getEnvironment().getProperty("server.shutdown"));
            assertEquals("5s", service.context.getEnvironment().getProperty("spring.lifecycle.timeout-per-shutdown-phase"));
            assertEquals(200, service.http.send(service.request("/actuator/health/readiness", Duration.ofSeconds(2)),
                    HttpResponse.BodyHandlers.ofString()).statusCode());
            service.beginClose().get(5, TimeUnit.SECONDS);
            assertTrue(service.refusing.await(1, TimeUnit.SECONDS));
            assertFalse(service.context.isActive());
        }
    }

    @Test
    void waitsForAcceptedRequestToCompleteBeforeClosing() throws Exception {
        try (var service = new RunningService()) {
            var request = service.startWork();
            assertTrue(service.gate.entered.await(3, TimeUnit.SECONDS));
            var shutdown = service.beginClose();
            assertTrue(service.refusing.await(3, TimeUnit.SECONDS));
            assertThrows(TimeoutException.class, () -> shutdown.get(100, TimeUnit.MILLISECONDS));
            assertFalse(service.gate.completed.get());
            service.gate.release.countDown();
            assertEquals(200, request.get(3, TimeUnit.SECONDS).statusCode());
            assertTrue(service.gate.completed.get());
            shutdown.get(5, TimeUnit.SECONDS);
            assertFalse(service.context.isActive());
        }
    }

    @Test
    void stopsServingFreshConnectionsWhileAcceptedRequestDrains() throws Exception {
        try (var service = new RunningService()) {
            var request = service.startWork();
            assertTrue(service.gate.entered.await(3, TimeUnit.SECONDS));
            var shutdown = service.beginClose();
            assertTrue(service.refusing.await(3, TimeUnit.SECONDS));
            await().pollDelay(Duration.ZERO).pollInterval(Duration.ofMillis(50))
                    .atMost(Duration.ofSeconds(2)).until(service::freshRequestFails);
            assertFalse(shutdown.isDone());
            service.gate.release.countDown();
            assertEquals(200, request.get(3, TimeUnit.SECONDS).statusCode());
            shutdown.get(5, TimeUnit.SECONDS);
        }
    }

    @Test
    void expiredGracePeriodDoesNotCompleteWorkOrRollBackItsEarlierEffect() throws Exception {
        try (var service = new RunningService("--spring.lifecycle.timeout-per-shutdown-phase=1s")) {
            service.startWork();
            assertTrue(service.gate.entered.await(3, TimeUnit.SECONDS));
            assertEquals(1, service.gate.effects.get());
            service.beginClose().get(10, TimeUnit.SECONDS);
            assertFalse(service.context.isActive());
            assertEquals(1, service.gate.release.getCount());
            assertFalse(service.gate.completed.get());
            assertEquals(1, service.gate.effects.get());
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class InFlightSources {
        @Bean
        RequestGate requestGate() {
            return new RequestGate();
        }

        @Bean
        InFlightController inFlightController(RequestGate gate) {
            return new InFlightController(gate);
        }
    }

    @RestController
    static class InFlightController {
        private final RequestGate gate;

        InFlightController(RequestGate gate) {
            this.gate = gate;
        }

        @GetMapping("/test/inflight")
        ResponseEntity<String> work() {
            gate.effects.incrementAndGet();
            gate.entered.countDown();
            try {
                if (!gate.release.await(15, TimeUnit.SECONDS)) {
                    return ResponseEntity.status(504).body("Test gate expired");
                }
                gate.completed.set(true);
                return ResponseEntity.ok("Completed");
            } catch (InterruptedException interruption) {
                Thread.currentThread().interrupt();
                return ResponseEntity.status(503).body("Interrupted during shutdown");
            }
        }
    }

    static class RequestGate {
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);
        final AtomicInteger effects = new AtomicInteger();
        final AtomicBoolean completed = new AtomicBoolean();
    }

    static class RunningService implements AutoCloseable {
        final ServletWebServerApplicationContext context;
        final RequestGate gate;
        final HttpClient http;
        final CountDownLatch refusing = new CountDownLatch(1);
        final ExecutorService closer = Executors.newVirtualThreadPerTaskExecutor();
        private final int port;
        private Future<?> shutdown;
        private CompletableFuture<HttpResponse<String>> inFlight;

        RunningService(String... overrides) {
            var args = new ArrayList<>(List.of("--server.port=0", "--spring.main.banner-mode=off", "--logging.level.root=WARN"));
            args.addAll(List.of(overrides));
            context = (ServletWebServerApplicationContext) new SpringApplicationBuilder(
                    ServiceHealthApplication.class, InFlightSources.class).run(args.toArray(String[]::new));
            gate = context.getBean(RequestGate.class);
            port = context.getWebServer().getPort();
            http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();
            context.addApplicationListener(event -> {
                if (event instanceof AvailabilityChangeEvent<?> change
                        && change.getState() == ReadinessState.REFUSING_TRAFFIC) {
                    refusing.countDown();
                }
            });
        }

        HttpRequest request(String path, Duration timeout) {
            return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).timeout(timeout).GET().build();
        }

        CompletableFuture<HttpResponse<String>> startWork() {
            inFlight = http.sendAsync(request("/test/inflight", Duration.ofSeconds(20)), HttpResponse.BodyHandlers.ofString());
            return inFlight;
        }

        Future<?> beginClose() {
            if (shutdown == null) shutdown = closer.submit(context::close);
            return shutdown;
        }

        boolean freshRequestFails() throws InterruptedException {
            // A new client avoids reusing a connection accepted before shutdown.
            try (var probe = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(300)).build()) {
                try {
                    probe.send(request("/api/courses", Duration.ofMillis(300)), HttpResponse.BodyHandlers.discarding());
                    return false;
                } catch (IOException unavailable) {
                    return true;
                }
            }
        }

        @Override
        public void close() throws Exception {
            gate.release.countDown();
            try {
                if (shutdown == null) context.close();
                else shutdown.get(10, TimeUnit.SECONDS);
            } finally {
                if (inFlight != null && !inFlight.isDone()) inFlight.cancel(true);
                http.close();
                closer.close();
            }
        }
    }
}
