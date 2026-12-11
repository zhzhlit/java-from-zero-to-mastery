package io.github.javamastery.exercises.serviceresilience;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class ResilienceDemo {
    public static void main(String[] args) throws Exception {
        var calls = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            server.setExecutor(executor);
            server.createContext("/api/courses/1", exchange -> {
                byte[] body = "{\"id\":1,\"title\":\"Retry budget basics\"}".getBytes(StandardCharsets.UTF_8);
                int status = calls.incrementAndGet() == 1 ? 503 : 200;
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                try (exchange) {
                    exchange.sendResponseHeaders(status, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            try (var client = new BoundedCourseClient(URI.create("http://127.0.0.1:" + server.getAddress().getPort()),
                    3, Duration.ofSeconds(1), Duration.ofMillis(25))) {
                var course = client.find(1, Duration.ofSeconds(3)).orElseThrow();
                if (calls.get() != 2) throw new IllegalStateException("Expected exactly two attempts");
                System.out.println("course=" + course.title() + ", attempts=" + calls.get());
            } finally {
                server.stop(0);
            }
        }
    }
}
