package io.github.javamastery.exercises.serviceresilience;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class BulkheadDemo {
    public static void main(String[] args) throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            server.setExecutor(executor);
            server.createContext("/api/courses/1", exchange -> {
                byte[] body = "{\"id\":1,\"title\":\"Bulkhead basics\"}".getBytes(StandardCharsets.UTF_8);
                try (exchange) {
                    exchange.sendResponseHeaders(200, body.length);
                    entered.countDown();
                    try {
                        if (!release.await(5, TimeUnit.SECONDS)) throw new IOException("Demo release timed out");
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                        throw new IOException("Demo server interrupted", error);
                    }
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            try (var client = new BoundedCourseClient(URI.create("http://127.0.0.1:" + server.getAddress().getPort()),
                    3, Duration.ofSeconds(3), Duration.ZERO)) {
                var bulkhead = new BulkheadCourseClient(client, 1);
                try {
                    var first = executor.submit(() -> bulkhead.find(1, Duration.ofSeconds(4)));
                    if (!entered.await(2, TimeUnit.SECONDS)) throw new IllegalStateException("First lookup did not arrive");
                    boolean rejected = false;
                    try {
                        bulkhead.find(1, Duration.ofSeconds(4));
                    } catch (BulkheadFullException expected) {
                        rejected = true;
                    }
                    if (!rejected) throw new IllegalStateException("Expected full bulkhead rejection");
                    release.countDown();
                    var course = first.get(3, TimeUnit.SECONDS).orElseThrow();
                    bulkhead.find(1, Duration.ofSeconds(4)).orElseThrow();
                    System.out.println("rejected=true, recovered=true, course=" + course.title());
                } finally {
                    release.countDown();
                }
            } finally {
                server.stop(0);
            }
        }
    }
}
