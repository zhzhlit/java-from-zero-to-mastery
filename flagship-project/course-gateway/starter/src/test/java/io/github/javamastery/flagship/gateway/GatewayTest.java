package io.github.javamastery.flagship.gateway;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Implement Route first")
class GatewayTest {
    private static final String TAG = "W/\"catalog-v1\"";
    private final AtomicInteger calls = new AtomicInteger();
    private final HttpClient client = HttpClient.newHttpClient();
    private HttpServer web;
    private HttpServer catalog;
    private CourseGateway gateway;

    @BeforeEach
    void start() throws IOException {
        web = upstream("web");
        catalog = upstream("catalog");
        gateway = new CourseGateway(0, web.getAddress().getPort(), catalog.getAddress().getPort());
    }

    private HttpServer upstream(String name) throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                calls.incrementAndGet();
                var headers = exchange.getRequestHeaders();
                var body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                var text = name + " " + exchange.getRequestMethod() + " " + exchange.getRequestURI()
                        + " " + headers.getFirst("Cookie") + " " + headers.getFirst("X-CSRF-TOKEN")
                        + " " + headers.getFirst("Content-Type") + " " + body;
                var bytes = text.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Set-Cookie", "JSESSIONID=new");
                exchange.getResponseHeaders().add("X-Catalog-Source", "local-fallback");
                exchange.getResponseHeaders().add("ETag", TAG);
                if (TAG.equals(headers.getFirst("If-None-Match"))) {
                    exchange.sendResponseHeaders(304, -1);
                    return;
                }
                exchange.sendResponseHeaders(exchange.getRequestURI().getPath().endsWith("/retry") ? 409 : 200, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start();
        return server;
    }

    @AfterEach
    void stop() {
        if (gateway != null) gateway.close();
        if (web != null) web.stop(0);
        if (catalog != null) catalog.stop(0);
        client.close();
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        return send(method, path, body, null);
    }

    private HttpResponse<String> send(String method, String path, String body, String tag) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + gateway.port() + path))
                .header("Cookie", "JSESSIONID=old").header("X-CSRF-TOKEN", "token")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .method(method, HttpRequest.BodyPublishers.ofString(body));
        if (tag != null) request.header("If-None-Match", tag);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void serviceNamesAreNotUrls() {
        assertEquals(URI.create("http://web:8080"), CourseGateway.endpoint("web", 8080));
        assertEquals(URI.create("http://catalog:18081"), CourseGateway.endpoint("catalog", 18081));
        assertThrows(IllegalArgumentException.class, () -> CourseGateway.endpoint("web/path", 8080));
        assertThrows(IllegalArgumentException.class, () -> CourseGateway.endpoint("user@web", 8080));
        assertThrows(IllegalArgumentException.class, () -> CourseGateway.endpoint("web", 65536));
    }

    @Test
    void catalogRewritesPathAndIsolatesBothDirections() throws Exception {
        var response = send("GET", "/api/catalog/courses/JAVA-CORE", "");
        assertEquals("catalog GET /catalog/courses/JAVA-CORE null null null ", response.body());
        assertTrue(response.headers().allValues("Set-Cookie").isEmpty());
    }

    @Test
    void forwardsValidatorsOnlyOnThePublicCatalogRoute() throws Exception {
        var initial = send("GET", "/api/catalog/courses/JAVA-CORE", "");
        assertEquals(200, initial.statusCode());
        assertEquals(TAG, initial.headers().firstValue("ETag").orElseThrow());

        var catalog = send("GET", "/api/catalog/courses/JAVA-CORE", "", TAG);
        assertEquals(304, catalog.statusCode());
        assertEquals("", catalog.body());
        assertEquals(TAG, catalog.headers().firstValue("ETag").orElseThrow());
        assertTrue(catalog.headers().allValues("Set-Cookie").isEmpty());

        var web = send("GET", "/api/courses/JAVA-CORE/progress", "", TAG);
        assertEquals(200, web.statusCode());
        assertTrue(web.headers().allValues("ETag").isEmpty());
        assertTrue(web.body().contains("JSESSIONID=old"));
    }

    @Test
    void lessonQuestionKeepsEncodedQueryAndUsesWeb() throws Exception {
        String path = "/api/courses/catalog/answers?q=%E6%95%B0%E7%BB%84";
        assertTrue(send("GET", path, "").body().startsWith("web GET " + path + " "));
        assertEquals(404, send("POST", path, "").statusCode());
    }

    @Test
    void explanationOnlyAcceptsPostWithoutQuery() throws Exception {
        String path = "/api/courses/catalog/explanations";
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + gateway.port() + path))
                .header("Cookie", "JSESSIONID=old").header("X-CSRF-TOKEN", "token")
                .header("Content-Type", "text/plain")
                .POST(HttpRequest.BodyPublishers.ofString("数组下标")).build();
        assertEquals("web POST " + path + " JSESSIONID=old token text/plain 数组下标",
                client.send(request, HttpResponse.BodyHandlers.ofString()).body());
        assertEquals(404, send("GET", path, "").statusCode());
        assertEquals(404, send("POST", path + "?q=test", "").statusCode());
    }

    @Test
    void webKeepsFormSessionAndRawQuery() throws Exception {
        var login = send("POST", "/api/login", "username=alice&password=a%2Bb");
        assertEquals("web POST /api/login JSESSIONID=old token application/x-www-form-urlencoded username=alice&password=a%2Bb",
                login.body());
        assertEquals("JSESSIONID=new", login.headers().firstValue("Set-Cookie").orElseThrow());
        String path = "/api/courses/catalog/pages?q=%E8%AF%BE%2B&page=1&size=2";
        assertTrue(send("GET", path, "").body().startsWith("web GET " + path + " "));
        var detail = send("GET", "/api/courses/JAVA-CORE", "");
        assertEquals("local-fallback", detail.headers().firstValue("X-Catalog-Source").orElseThrow());
    }

    @Test
    void preservesConflictWithoutReplayingPost() throws Exception {
        var response = send("POST", "/api/courses/JAVA-CORE/stats/retry?revision=old", "");
        assertEquals(409, response.statusCode());
        assertEquals(1, calls.get());
    }

    @Test
    void rejectsUnexpectedRoutesAndLargeBodiesBeforeForwarding() throws Exception {
        assertEquals(404, send("POST", "/api/catalog/courses/JAVA-CORE", "").statusCode());
        assertEquals(404, send("GET", "/api/catalog/courses/JAVA-CORE?user=x", "").statusCode());
        assertEquals(404, send("GET", "/api/courses/%2e%2e", "").statusCode());
        assertEquals(404, send("GET", "/actuator", "").statusCode());
        assertEquals(413, send("PUT", "/api/courses/JAVA-CORE/lessons/core-oop/progress", "a".repeat(16385)).statusCode());
        assertEquals(0, calls.get());
    }

    @Test
    void unavailableCatalogDoesNotBlockWeb() throws Exception {
        catalog.stop(0);
        catalog = null;
        assertEquals(502, send("GET", "/api/catalog/courses/JAVA-CORE", "").statusCode());
        assertEquals(200, send("GET", "/api/session", "").statusCode());
    }
}
