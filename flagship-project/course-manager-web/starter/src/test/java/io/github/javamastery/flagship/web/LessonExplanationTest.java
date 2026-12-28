package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.flagship.web.LessonExplanation.Status.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete lesson retrieval and model generation first")
class LessonExplanationTest {
    private final LessonAnswers lessons = new LessonAnswers();
    private final ObjectMapper mapper = new ObjectMapper();
    private final AtomicInteger calls = new AtomicInteger();
    private final CountDownLatch received = new CountDownLatch(1);
    private final CountDownLatch release = new CountDownLatch(1);
    private HttpServer server;
    private volatile String request;
    private volatile String reply = """
            {"choices":[{"finish_reason":"stop","message":{"content":"第一个元素的下标是零。"}}]}
            """;

    LessonExplanationTest() throws IOException {}

    @AfterEach
    void stop() throws IOException {
        release.countDown();
        if (server != null) server.stop(0);
        lessons.close();
    }

    private LessonExplanation start(int budget) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            try (exchange) {
                calls.incrementAndGet();
                request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                received.countDown();
                var bytes = reply.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, bytes.length);
                if (release.await(5, TimeUnit.SECONDS)) exchange.getResponseBody().write(bytes);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        });
        server.start();
        return new LessonExplanation(lessons, mapper, server.getAddress().getPort(), "local", budget);
    }

    @Test
    void onlySendsTheRetrievedPassageAndKeepsTheOriginalCitation() throws Exception {
        release.countDown();
        try (var api = start(3000)) {
            assertEquals(NOT_FOUND, api.explain("星际航行").status());
            assertEquals(0, calls.get());
            var result = api.explain("数组索引从几开始");
            assertEquals(GENERATED, result.status());
            assertEquals("第一个元素的下标是零。", result.explanation());
            assertEquals(lessons.answer("数组下标"), result.evidence());
            var body = mapper.readTree(request);
            assertEquals(result.evidence().text(), body.at("/messages/1/content").asText());
            assertFalse(request.contains("数组索引从几开始"));
            assertEquals(128, body.path("max_tokens").asInt());
            assertEquals(1, calls.get());
        }
    }

    @Test
    void rejectsIncompleteOrUnusableCompletions() throws Exception {
        release.countDown();
        try (var api = start(3000)) {
            for (var invalid : new String[] {reply.replace("stop", "length"),
                    reply.replace("第一个元素的下标是零。", "UNKNOWN"), "{}", "not-json"}) {
                reply = invalid;
                var result = api.explain("数组下标");
                assertEquals(UNAVAILABLE, result.status());
                assertEquals(lessons.answer("数组下标"), result.evidence());
                assertNull(result.explanation());
            }
        }
    }

    @Test
    void limitsConcurrencyAndBoundsTheWaitForTheResponseBody() throws Exception {
        try (var api = start(1500); var executor = Executors.newSingleThreadExecutor()) {
            var first = executor.submit(() -> api.explain("数组下标"));
            assertTrue(received.await(3, TimeUnit.SECONDS));
            assertEquals(BUSY, api.explain("数组下标").status());
            assertEquals(UNAVAILABLE, first.get(3, TimeUnit.SECONDS).status());
            assertEquals(1, calls.get());
            release.countDown();
            assertEquals(GENERATED, api.explain("数组下标").status());
        }
    }
}
