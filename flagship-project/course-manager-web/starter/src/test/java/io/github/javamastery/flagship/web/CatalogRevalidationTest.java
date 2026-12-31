package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Disabled("Complete conditional catalog requests and snapshot handling first")
class CatalogRevalidationTest {
    private static final String TAG = "W/\"catalog-v1\"";
    private static final String DETAIL = """
            {"code":"JAVA-CORE","title":"Remote","level":"CORE","lessons":[]}
            """;
    record Reply(int status, String tag, String cacheControl) {}

    @Test
    void reusesOnlyTheBodyConfirmedBy304AndClearsItOn404() throws IOException {
        var local = mock(CourseDetailCache.class);
        var requests = new AtomicReferenceArray<String>(4);
        var replies = List.of(new Reply(200, TAG, null), new Reply(304, TAG, null),
                new Reply(404, null, null), new Reply(304, TAG, null));

        withCatalog(local, replies, requests, client -> {
            var initial = client.find(" java-core ");
            assertEquals("Remote", initial.detail().title());
            assertEquals(initial, client.find("JAVA-CORE"));
            assertThrows(CourseNotFoundException.class, () -> client.find("JAVA-CORE"));
            assertEquals(503, assertThrows(ResponseStatusException.class,
                    () -> client.find("JAVA-CORE")).getStatusCode().value());
        });

        assertNull(requests.get(0));
        assertEquals(TAG, requests.get(1));
        assertEquals(TAG, requests.get(2));
        assertNull(requests.get(3));
        verifyNoInteractions(local);
    }

    @Test
    void noStoreDoesNotRetainABodyAndAnOutageIsNotARevalidation() throws IOException {
        var local = mock(CourseDetailCache.class);
        var requests = new AtomicReferenceArray<String>(3);
        var replies = List.of(new Reply(200, TAG, "private, no-store"),
                new Reply(200, TAG, null), new Reply(502, null, null));

        withCatalog(local, replies, requests, client -> {
            assertEquals("Remote", client.find("JAVA-CORE").detail().title());
            assertEquals("Remote", client.find("JAVA-CORE").detail().title());
            assertEquals(503, assertThrows(ResponseStatusException.class,
                    () -> client.find("JAVA-CORE")).getStatusCode().value());
        });

        assertNull(requests.get(0));
        assertNull(requests.get(1));
        assertEquals(TAG, requests.get(2));
        verifyNoInteractions(local);
    }

    @Test
    void acceptsAnEquivalentTagButDiscardsMismatchedOrMissingTags() throws IOException {
        var local = mock(CourseDetailCache.class);
        var requests = new AtomicReferenceArray<String>(6);
        var replies = List.of(new Reply(200, TAG, null), new Reply(304, "\"catalog-v1\"", null),
                new Reply(304, "\"other-version\"", null), new Reply(200, TAG, null),
                new Reply(304, null, null), new Reply(200, TAG, null));

        withCatalog(local, replies, requests, client -> {
            var initial = client.find("JAVA-CORE");
            assertEquals(initial, client.find("JAVA-CORE"));
            assertEquals(503, assertThrows(ResponseStatusException.class,
                    () -> client.find("JAVA-CORE")).getStatusCode().value());
            assertEquals(initial, client.find("JAVA-CORE"));
            assertEquals(503, assertThrows(ResponseStatusException.class,
                    () -> client.find("JAVA-CORE")).getStatusCode().value());
            assertEquals(initial, client.find("JAVA-CORE"));
        });

        assertEquals(TAG, requests.get(1));
        assertEquals(TAG, requests.get(2));
        assertNull(requests.get(3));
        assertEquals(TAG, requests.get(4));
        assertNull(requests.get(5));
        verifyNoInteractions(local);
    }

    @Test
    void delayed304UsesItsOriginalBodyWithoutReplacingTheNewerSnapshot() throws Exception {
        String updatedTag = "\"catalog-v2\"";
        var local = mock(CourseDetailCache.class);
        var arrived = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var requests = new AtomicReferenceArray<String>(4);
        var calls = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try (var handlers = Executors.newVirtualThreadPerTaskExecutor();
             var callers = Executors.newSingleThreadExecutor()) {
            server.setExecutor(handlers);
            server.createContext("/catalog/courses/JAVA-CORE", exchange -> {
                try (exchange) {
                    int index = calls.getAndIncrement();
                    requests.set(index, exchange.getRequestHeaders().getFirst("If-None-Match"));
                    if (index == 1) {
                        arrived.countDown();
                        try {
                            if (!release.await(10, TimeUnit.SECONDS)) return;
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                    switch (index) {
                        case 0 -> respond(exchange, new Reply(200, TAG, null), DETAIL);
                        case 1 -> respond(exchange, new Reply(304, TAG, null), "");
                        case 2 -> respond(exchange, new Reply(200, updatedTag, null), DETAIL.replace("Remote", "Updated"));
                        case 3 -> respond(exchange, new Reply(304, updatedTag, null), "");
                        default -> exchange.sendResponseHeaders(500, -1);
                    }
                }
            });
            server.start();
            try (var client = new CatalogClient(local, new ObjectMapper(), "127.0.0.1",
                    server.getAddress().getPort(), 10000, false)) {
                assertEquals("Remote", client.find("JAVA-CORE").detail().title());
                var delayed = callers.submit(() -> client.find("JAVA-CORE"));
                try {
                    assertTrue(arrived.await(5, TimeUnit.SECONDS), "First revalidation did not reach the server");
                    assertEquals("Updated", client.find("JAVA-CORE").detail().title());
                } finally {
                    release.countDown();
                }
                assertEquals("Remote", delayed.get(5, TimeUnit.SECONDS).detail().title());
                assertEquals("Updated", client.find("JAVA-CORE").detail().title());
            } finally {
                server.stop(0);
            }
        }
        assertEquals(4, calls.get());
        assertEquals(TAG, requests.get(1));
        assertEquals(TAG, requests.get(2));
        assertEquals(updatedTag, requests.get(3));
        verifyNoInteractions(local);
    }

    private void withCatalog(CourseDetailCache local, List<Reply> replies,
                             AtomicReferenceArray<String> requests,
                             java.util.function.Consumer<CatalogClient> check) throws IOException {
        var calls = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/catalog/courses/JAVA-CORE", exchange -> {
            try (exchange) {
                int index = calls.getAndIncrement();
                var reply = replies.get(index);
                requests.set(index, exchange.getRequestHeaders().getFirst("If-None-Match"));
                respond(exchange, reply, DETAIL);
            }
        });
        server.start();
        try (var client = new CatalogClient(local, new ObjectMapper(), "127.0.0.1",
                server.getAddress().getPort(), 2000, false)) {
            check.accept(client);
            assertEquals(replies.size(), calls.get());
        } finally {
            server.stop(0);
        }
    }

    private static void respond(HttpExchange exchange, Reply reply, String detail) throws IOException {
        if (reply.tag() != null) exchange.getResponseHeaders().set("ETag", reply.tag());
        if (reply.cacheControl() != null) exchange.getResponseHeaders().set("Cache-Control", reply.cacheControl());
        if (reply.status() == 200) {
            var body = detail.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
        } else {
            exchange.sendResponseHeaders(reply.status(), -1);
        }
    }
}
