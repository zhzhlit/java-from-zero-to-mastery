package io.github.javamastery.exercises.serviceresilience;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete the bounded retry policy before enabling these tests")
class BoundedCourseClientTest {
    private static final String COURSE = "{\"id\":1,\"title\":\"Retry budget basics\"}";
    private static final Duration BUDGET = Duration.ofSeconds(5);
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicReference<HttpHandler> action = new AtomicReference<>();
    private final CountDownLatch bodyGate = new CountDownLatch(1);
    private final CountDownLatch headersSent = new CountDownLatch(1);
    private HttpServer server;
    private ExecutorService executor;
    private BoundedCourseClient client;
    private URI baseUrl;

    @BeforeEach
    void startServerAndWarmConnection() throws Exception {
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(executor);
        action.set(exchange -> reply(exchange, 200, COURSE));
        server.createContext("/api/courses/", exchange -> {
            calls.incrementAndGet();
            action.get().handle(exchange);
        });
        server.start();
        baseUrl = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        configure(3, Duration.ofSeconds(2), Duration.ofMillis(10));
    }

    private void configure(int attempts, Duration timeout, Duration backoff) throws Exception {
        if (client != null) client.close();
        client = new BoundedCourseClient(baseUrl, attempts, timeout, backoff);
        client.find(1, BUDGET).orElseThrow();
        calls.set(0);
    }

    @AfterEach
    void stopOnlyOwnResources() {
        bodyGate.countDown();
        try {
            if (client != null) client.close();
        } finally {
            try {
                if (server != null) server.stop(0);
            } finally {
                if (executor != null) executor.close();
            }
        }
    }

    @Test
    void successfulLookupUsesOneAttempt() throws Exception {
        assertEquals(new Course(1, "Retry budget basics"), client.find(1, BUDGET).orElseThrow());
        assertEquals(1, calls.get());
    }

    @Test
    void retries503ThenReturnsCourse() throws Exception {
        action.set(exchange -> reply(exchange, calls.get() == 1 ? 503 : 200, COURSE));
        assertEquals(1, client.find(1, BUDGET).orElseThrow().id());
        assertEquals(2, calls.get());
    }

    @Test
    void notFoundIsEmptyWithoutRetry() throws Exception {
        action.set(exchange -> reply(exchange, 404, "missing"));
        assertTrue(client.find(999, BUDGET).isEmpty());
        assertEquals(1, calls.get());
    }

    @Test
    void otherServerErrorsAreNotWhitelistedForRetry() {
        action.set(exchange -> reply(exchange, 500, "failed"));
        assertEquals(500, assertThrows(HttpStatusException.class, () -> client.find(1, BUDGET)).status());
        assertEquals(1, calls.get());
    }

    @Test
    void retryLimitIncludesTheFirstAttempt() {
        action.set(exchange -> reply(exchange, 503, "busy"));
        assertEquals(503, assertThrows(HttpStatusException.class, () -> client.find(1, BUDGET)).status());
        assertEquals(3, calls.get());
    }

    @Test
    void refusesBackoffThatCannotFitInsteadOfResettingBudget() throws Exception {
        configure(3, Duration.ofSeconds(2), Duration.ofSeconds(5));
        action.set(exchange -> reply(exchange, 503, "busy"));
        long started = System.nanoTime();
        assertThrows(BudgetExceededException.class, () -> client.find(1, Duration.ofMillis(500)));
        assertTrue(Duration.ofNanos(System.nanoTime() - started).compareTo(Duration.ofSeconds(3)) < 0);
        assertEquals(1, calls.get());
    }

    @Test
    void wholeBudgetAlsoBoundsAResponseBodyAfterHeadersArrive() throws Exception {
        action.set(this::blockedBody);
        assertThrows(BudgetExceededException.class, () -> client.find(1, Duration.ofMillis(500)));
        assertEquals(0, headersSent.getCount());
        assertEquals(1, calls.get());
        action.set(exchange -> reply(exchange, 200, COURSE));
        bodyGate.countDown();
        assertEquals(1, client.find(1, BUDGET).orElseThrow().id());
        assertEquals(2, calls.get());
    }

    @Test
    void attemptTimeoutIsSeparateFromTheWholeBudgetAndNotRetried() throws Exception {
        configure(3, Duration.ofMillis(500), Duration.ZERO);
        action.set(this::blockedBody);
        var failure = assertThrows(HttpTimeoutException.class, () -> client.find(1, BUDGET));
        assertFalse(failure instanceof BudgetExceededException);
        assertEquals(0, headersSent.getCount());
        assertEquals(1, calls.get());
    }

    @Test
    void interruptedWaitStopsWithoutAnotherAttempt() throws Exception {
        action.set(this::blockedBody);
        var failure = new AtomicReference<Throwable>();
        Thread caller = Thread.ofPlatform().start(() -> {
            try {
                client.find(1, BUDGET);
            } catch (Throwable error) {
                failure.set(error);
            }
        });
        try {
            assertTrue(headersSent.await(3, TimeUnit.SECONDS));
            caller.interrupt();
            caller.join(3000);
            assertFalse(caller.isAlive());
            assertInstanceOf(InterruptedException.class, failure.get());
            assertEquals(1, calls.get());
        } finally {
            bodyGate.countDown();
            caller.interrupt();
            caller.join(3000);
        }
    }

    @Test
    void rejectsInvalidInputBeforeSendingAnything() {
        assertThrows(IllegalArgumentException.class, () -> client.find(0, BUDGET));
        assertThrows(IllegalArgumentException.class, () -> client.find(1, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> client.find(1, Duration.ofSeconds(31)));
        assertThrows(IllegalArgumentException.class, () -> new BoundedCourseClient(baseUrl, 0, BUDGET, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new BoundedCourseClient(baseUrl, 3, Duration.ZERO, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new BoundedCourseClient(baseUrl, 3, BUDGET, Duration.ofSeconds(-1)));
        assertThrows(IllegalArgumentException.class, () -> new BoundedCourseClient(baseUrl, 3, BUDGET, Duration.ofSeconds(31)));
        assertEquals(0, calls.get());
    }

    @Test
    void invalidJsonIsNotRetried() {
        for (String body : new String[]{"invalid-json", "null", "{\"id\":2,\"title\":\"wrong course\"}",
                "{\"id\":1,\"title\":null}"}) {
            action.set(exchange -> reply(exchange, 200, body));
            assertThrows(IOException.class, () -> client.find(1, BUDGET));
            assertEquals(1, calls.get());
            calls.set(0);
        }
    }

    private void blockedBody(HttpExchange exchange) throws IOException {
        byte[] body = COURSE.getBytes(StandardCharsets.UTF_8);
        try (exchange) {
            exchange.sendResponseHeaders(200, body.length);
            headersSent.countDown();
            try {
                if (!bodyGate.await(10, TimeUnit.SECONDS)) throw new IOException("Test body gate timed out");
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new IOException("Test server interrupted", error);
            }
            exchange.getResponseBody().write(body);
        }
    }

    private static void reply(HttpExchange exchange, int status, String value) throws IOException {
        byte[] body = value.getBytes(StandardCharsets.UTF_8);
        try (exchange) {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
        }
    }
}
