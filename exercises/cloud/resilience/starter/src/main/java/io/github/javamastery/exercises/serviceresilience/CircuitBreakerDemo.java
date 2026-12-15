package io.github.javamastery.exercises.serviceresilience;

import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class CircuitBreakerDemo {
    public static void main(String[] args) throws Exception {
        var healthy = new AtomicBoolean();
        var calls = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try (var workers = Executors.newVirtualThreadPerTaskExecutor();
             var timer = Executors.newSingleThreadScheduledExecutor()) {
            server.setExecutor(workers);
            server.createContext("/api/courses/1", exchange -> {
                calls.incrementAndGet();
                byte[] body = "{\"id\":1,\"title\":\"Circuit breaker basics\"}".getBytes(StandardCharsets.UTF_8);
                try (exchange) {
                    exchange.sendResponseHeaders(healthy.get() ? 200 : 503, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            try (var raw = new BoundedCourseClient(URI.create("http://127.0.0.1:" + server.getAddress().getPort()),
                    3, Duration.ofSeconds(1), Duration.ZERO)) {
                var breaker = CatalogCircuitBreakers.create("catalog-demo");
                var client = new CircuitBreakingCourseClient(new BulkheadCourseClient(raw, 2), breaker);
                for (int index = 0; index < 2; index++) {
                    try {
                        client.find(1, Duration.ofSeconds(3));
                        throw new IllegalStateException("Expected catalog failure");
                    } catch (HttpStatusException expected) {
                        if (expected.status() != 503) throw expected;
                    }
                }
                if (breaker.getState() != CircuitBreaker.State.OPEN) throw new IllegalStateException("Expected open circuit");
                int before = calls.get();
                try {
                    client.find(1, Duration.ofSeconds(3));
                    throw new IllegalStateException("Expected circuit rejection");
                } catch (CallNotPermittedException expected) {
                    if (calls.get() != before) throw new IllegalStateException("Rejected call reached catalog");
                }
                healthy.set(true);
                var recovered = timer.schedule(() -> client.find(1, Duration.ofSeconds(3)),
                        CatalogCircuitBreakers.OPEN_WAIT.plusMillis(100).toMillis(), TimeUnit.MILLISECONDS);
                var course = recovered.get(8, TimeUnit.SECONDS).orElseThrow();
                if (breaker.getState() != CircuitBreaker.State.CLOSED) throw new IllegalStateException("Expected recovered circuit");
                System.out.println("opened=true, rejected=true, recovered=true, course=" + course.title());
            } finally {
                server.stop(0);
            }
        }
    }
}
