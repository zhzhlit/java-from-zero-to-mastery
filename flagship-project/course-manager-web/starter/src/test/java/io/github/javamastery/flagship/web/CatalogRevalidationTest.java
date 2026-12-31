package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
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
                if (reply.tag() != null) exchange.getResponseHeaders().set("ETag", reply.tag());
                if (reply.cacheControl() != null) exchange.getResponseHeaders().set("Cache-Control", reply.cacheControl());
                if (reply.status() == 200) {
                    var body = DETAIL.getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                } else {
                    exchange.sendResponseHeaders(reply.status(), -1);
                }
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
}
