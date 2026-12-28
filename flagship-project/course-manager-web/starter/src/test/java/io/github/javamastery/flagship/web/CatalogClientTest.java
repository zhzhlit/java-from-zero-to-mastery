package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@org.junit.jupiter.api.Disabled("Implement CatalogClient.find")
class CatalogClientTest {
    private final CourseDetailCache local = mock(CourseDetailCache.class);
    private HttpServer server;
    private CatalogClient client;
    private final AtomicInteger calls = new AtomicInteger();
    private final CountDownLatch release = new CountDownLatch(1);
    private final CountDownLatch headers = new CountDownLatch(1);
    private boolean fallback;
    private boolean retryAfter;
    private boolean stall;
    private int budget = 2000;

    @AfterEach
    void stop() {
        release.countDown();
        if (server != null) server.stop(0);
        if (client != null) client.close();
    }

    private CatalogClient catalog(int status, String body, int... next) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/catalog/courses/JAVA-CORE", exchange -> {
            try (exchange) {
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                int attempt = calls.incrementAndGet();
                if (retryAfter) exchange.getResponseHeaders().set("Retry-After", "10");
                exchange.sendResponseHeaders(attempt == 1 || next.length == 0 ? status : next[0], bytes.length);
                headers.countDown();
                if (stall) {
                    try {
                        if (!release.await(5, TimeUnit.SECONDS)) return;
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start();
        client = new CatalogClient(local, new ObjectMapper(), "127.0.0.1", server.getAddress().getPort(), budget, fallback);
        return client;
    }

    @Test
    void rejectsCatalogUrlInsteadOfHost() {
        assertThrows(IllegalArgumentException.class,
                () -> new CatalogClient(local, new ObjectMapper(), "host/path", 8080, budget, false));
    }

    @Test
    void portZeroKeepsLocalCache() {
        new CatalogClient(local, new ObjectMapper(), "127.0.0.1", 0, budget, true).find("java-core");
        verify(local).find("java-core");
    }

    @Test
    void readsNormalizedRemoteCourse() throws IOException {
        var client = catalog(200, """
                {"code":"JAVA-CORE","title":"Remote","level":"CORE","lessons":[]}
                """);
        assertEquals("Remote", client.find(" java-core ").detail().title());
        verifyNoInteractions(local);
    }

    @Test
    void preservesNotFound() throws IOException {
        fallback = true;
        var client = catalog(404, "{}");
        assertThrows(CourseNotFoundException.class, () -> client.find("JAVA-CORE"));
        verifyNoInteractions(local);
    }

    @Test
    void rejectsWrongCourse() throws IOException {
        fallback = true;
        var client = catalog(200, """
                {"code":"OTHER","title":"Remote","level":"CORE","lessons":[]}
                """);
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.find("JAVA-CORE")).getStatusCode().value());
    }

    @Test
    void unavailableServiceDoesNotSilentlyUseLocalData() throws IOException {
        var client = catalog(503, "{}");
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.find("JAVA-CORE")).getStatusCode().value());
        assertEquals(2, calls.get());
        verifyNoInteractions(local);
    }

    @Test
    void oneTransientFailureCanRecover() throws IOException {
        var client = catalog(503, """
                {"code":"JAVA-CORE","title":"Remote","level":"CORE","lessons":[]}
                """, 200);
        var result = client.find("JAVA-CORE");
        assertEquals("Remote", result.detail().title());
        assertEquals(false, result.degraded());
        assertEquals(2, calls.get());
        verifyNoInteractions(local);
    }

    @Test
    void retryAfterSkipsRetryAndMarksFallback() throws IOException {
        fallback = true;
        retryAfter = true;
        var detail = new CourseData.Detail("JAVA-CORE", "Local", "CORE", List.of());
        when(local.find("JAVA-CORE")).thenReturn(detail);
        var client = catalog(503, "{}");
        var response = new CourseController(null, client, null, null).detail("java-core");
        assertEquals(detail, response.getBody());
        assertEquals("local-fallback", response.getHeaders().getFirst("X-Catalog-Source"));
        assertEquals("no-store", response.getHeaders().getCacheControl());
        assertEquals(1, calls.get());
    }

    @Test
    void localMissCannotTurnAnOutageIntoNotFound() throws IOException {
        fallback = true;
        when(local.find("JAVA-CORE")).thenThrow(new CourseNotFoundException("Course not found"));
        var client = catalog(502, "{}");
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.find("JAVA-CORE")).getStatusCode().value());
        verify(local).find("JAVA-CORE");
        assertEquals(1, calls.get());
    }

    @Test
    void stalledBodyCannotHoldCallerAfterBudget() throws Exception {
        budget = 800;
        stall = true;
        var client = catalog(200, "{}");
        try (var executor = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
            var result = executor.submit(() -> assertThrows(ResponseStatusException.class,
                    () -> client.find("JAVA-CORE")));
            try {
                assertTrue(headers.await(2, TimeUnit.SECONDS));
                assertEquals(503, result.get(2, TimeUnit.SECONDS).getStatusCode().value());
                assertEquals(1, calls.get());
            } finally {
                release.countDown();
            }
        }
    }
}
