package io.github.javamastery.flagship.web;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@org.junit.jupiter.api.Disabled("Implement CatalogClient.find")
class CatalogClientTest {
    private final CourseDetailCache local = mock(CourseDetailCache.class);
    private HttpServer server;

    @AfterEach
    void stop() {
        if (server != null) server.stop(0);
    }

    private CatalogClient catalog(int status, String body) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/catalog/courses/JAVA-CORE", exchange -> {
            try (exchange) {
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start();
        return new CatalogClient(local, server.getAddress().getPort());
    }

    @Test
    void portZeroKeepsLocalCache() {
        new CatalogClient(local, 0).find("java-core");
        verify(local).find("java-core");
    }

    @Test
    void readsNormalizedRemoteCourse() throws IOException {
        var client = catalog(200, """
                {"code":"JAVA-CORE","title":"Remote","level":"CORE","lessons":[]}
                """);
        assertEquals("Remote", client.find(" java-core ").title());
        verifyNoInteractions(local);
    }

    @Test
    void preservesNotFound() throws IOException {
        var client = catalog(404, "{}");
        assertThrows(CourseNotFoundException.class, () -> client.find("JAVA-CORE"));
        verifyNoInteractions(local);
    }

    @Test
    void rejectsWrongCourse() throws IOException {
        var client = catalog(200, """
                {"code":"OTHER","title":"Remote","level":"CORE","lessons":[]}
                """);
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.find("JAVA-CORE")).getStatusCode().value());
    }

    @Test
    void unavailableServiceDoesNotSilentlyUseLocalData() throws IOException {
        var client = catalog(500, "{}");
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.find("JAVA-CORE")).getStatusCode().value());
        verifyNoInteractions(local);
    }
}
