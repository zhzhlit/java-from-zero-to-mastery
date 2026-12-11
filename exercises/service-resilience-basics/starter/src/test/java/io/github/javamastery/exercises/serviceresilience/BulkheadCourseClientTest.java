package io.github.javamastery.exercises.serviceresilience;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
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
import org.junit.jupiter.api.Timeout;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete bulkhead admission and permit ownership before enabling these tests")
@Timeout(15)
class BulkheadCourseClientTest {
    private static final String COURSE = "{\"id\":1,\"title\":\"Bulkhead basics\"}";
    private static final Duration BUDGET = Duration.ofSeconds(5);
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicReference<HttpHandler> action = new AtomicReference<>();
    private final CountDownLatch releaseBody = new CountDownLatch(1);
    private CountDownLatch arrived = new CountDownLatch(1);
    private HttpServer server;
    private ExecutorService executor;
    private BoundedCourseClient raw;
    private BulkheadCourseClient bulkhead;
    private URI baseUrl;

    @BeforeEach
    void startIsolatedServer() throws Exception {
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
        configure(Duration.ZERO);
    }

    private void configure(Duration backoff) throws Exception {
        if (raw != null) raw.close();
        raw = new BoundedCourseClient(baseUrl, 3, Duration.ofSeconds(3), backoff);
        raw.find(1, BUDGET).orElseThrow();
        calls.set(0);
        bulkhead = new BulkheadCourseClient(raw, 1);
    }

    @AfterEach
    void closeOnlyOwnResources() {
        releaseBody.countDown();
        try {
            if (raw != null) raw.close();
        } finally {
            try {
                if (server != null) server.stop(0);
            } finally {
                if (executor != null) executor.close();
            }
        }
    }

    @Test
    void rejectsWithoutSendingAndDoesNotInflatePermits() throws Exception {
        action.set(this::blockedBody);
        var first = executor.submit(() -> bulkhead.find(1, BUDGET));
        assertTrue(arrived.await(2, TimeUnit.SECONDS));
        for (int index = 0; index < 5; index++) {
            assertThrows(BulkheadFullException.class, () -> bulkhead.find(1, BUDGET));
        }
        assertEquals(1, calls.get());
        assertFalse(first.isDone());
        releaseBody.countDown();
        assertEquals(1, first.get(3, TimeUnit.SECONDS).orElseThrow().id());
        assertEquals(1, bulkhead.find(1, BUDGET).orElseThrow().id());
        assertEquals(2, calls.get());
    }

    @Test
    void configuredCapacityAllowsTwoButRejectsTheThird() throws Exception {
        bulkhead = new BulkheadCourseClient(raw, 2);
        arrived = new CountDownLatch(2);
        action.set(this::blockedBody);
        var first = executor.submit(() -> bulkhead.find(1, BUDGET));
        var second = executor.submit(() -> bulkhead.find(1, BUDGET));
        assertTrue(arrived.await(2, TimeUnit.SECONDS));
        assertThrows(BulkheadFullException.class, () -> bulkhead.find(1, BUDGET));
        assertEquals(2, calls.get());
        releaseBody.countDown();
        assertTrue(first.get(3, TimeUnit.SECONDS).isPresent());
        assertTrue(second.get(3, TimeUnit.SECONDS).isPresent());
    }

    @Test
    void permitCoversRetriesAndTheirBackoff() throws Exception {
        configure(Duration.ofSeconds(2));
        var firstResponse = new CountDownLatch(1);
        action.set(exchange -> {
            reply(exchange, calls.get() == 1 ? 503 : 200, COURSE);
            firstResponse.countDown();
        });
        var first = executor.submit(() -> bulkhead.find(1, BUDGET));
        assertTrue(firstResponse.await(2, TimeUnit.SECONDS));
        assertThrows(BulkheadFullException.class, () -> bulkhead.find(1, BUDGET));
        assertEquals(1, calls.get());
        assertTrue(first.get(4, TimeUnit.SECONDS).isPresent());
        assertEquals(2, calls.get());
        assertTrue(bulkhead.find(1, BUDGET).isPresent());
    }

    @Test
    void successAndNotFoundBothReturnTheirPermits() throws Exception {
        assertTrue(bulkhead.find(1, BUDGET).isPresent());
        action.set(exchange -> reply(exchange, 404, "missing"));
        assertTrue(bulkhead.find(999, BUDGET).isEmpty());
        assertHealthyLookup();
    }

    @Test
    void httpFailureReturnsItsPermitWithoutMaskingTheStatus() throws Exception {
        action.set(exchange -> reply(exchange, 500, "failed"));
        assertEquals(500, assertThrows(HttpStatusException.class, () -> bulkhead.find(1, BUDGET)).status());
        assertHealthyLookup();
    }

    @Test
    void responseParsingFailureReturnsItsPermit() throws Exception {
        action.set(exchange -> reply(exchange, 200, "invalid-json"));
        assertThrows(IOException.class, () -> bulkhead.find(1, BUDGET));
        assertHealthyLookup();
    }

    @Test
    void budgetFailureReturnsItsPermit() throws Exception {
        action.set(this::blockedBody);
        assertThrows(BudgetExceededException.class, () -> bulkhead.find(1, Duration.ofMillis(500)));
        releaseBody.countDown();
        assertHealthyLookup();
    }

    @Test
    void interruptedAdmittedCallReturnsItsPermit() throws Exception {
        action.set(this::blockedBody);
        var failure = new AtomicReference<Throwable>();
        Thread caller = Thread.ofPlatform().start(() -> {
            try {
                bulkhead.find(1, BUDGET);
            } catch (Throwable error) {
                failure.set(error);
            }
        });
        try {
            assertTrue(arrived.await(2, TimeUnit.SECONDS));
            caller.interrupt();
            caller.join(3000);
            assertFalse(caller.isAlive());
            assertInstanceOf(InterruptedException.class, failure.get());
            releaseBody.countDown();
            assertHealthyLookup();
        } finally {
            releaseBody.countDown();
            caller.interrupt();
            caller.join(3000);
        }
    }

    @Test
    void preInterruptedCallerDoesNotCreateOrTakeAPermit() throws Exception {
        action.set(this::blockedBody);
        var admitted = executor.submit(() -> bulkhead.find(1, BUDGET));
        assertTrue(arrived.await(2, TimeUnit.SECONDS));
        var failure = new AtomicReference<Throwable>();
        Thread interrupted = Thread.ofPlatform().start(() -> {
            Thread.currentThread().interrupt();
            try {
                bulkhead.find(1, BUDGET);
            } catch (Throwable error) {
                failure.set(error);
            }
        });
        try {
            interrupted.join(3000);
            assertFalse(interrupted.isAlive());
            assertInstanceOf(InterruptedException.class, failure.get());
            assertThrows(BulkheadFullException.class, () -> bulkhead.find(1, BUDGET));
            assertEquals(1, calls.get());
            releaseBody.countDown();
            assertTrue(admitted.get(3, TimeUnit.SECONDS).isPresent());
        } finally {
            interrupted.interrupt();
            interrupted.join(3000);
        }
    }

    @Test
    void instancesHaveIndependentLimitsNotAGlobalSemaphore() throws Exception {
        action.set(exchange -> {
            if (calls.get() == 1) blockedBody(exchange);
            else reply(exchange, 200, COURSE);
        });
        var first = executor.submit(() -> bulkhead.find(1, BUDGET));
        assertTrue(arrived.await(2, TimeUnit.SECONDS));
        var other = new BulkheadCourseClient(raw, 1);
        assertTrue(other.find(1, BUDGET).isPresent());
        assertThrows(BulkheadFullException.class, () -> bulkhead.find(1, BUDGET));
        assertEquals(2, calls.get());
        releaseBody.countDown();
        assertTrue(first.get(3, TimeUnit.SECONDS).isPresent());
    }

    @Test
    void invalidConfigurationAndArgumentsDoNotLeakPermits() throws Exception {
        assertThrows(NullPointerException.class, () -> new BulkheadCourseClient(null, 1));
        assertThrows(IllegalArgumentException.class, () -> new BulkheadCourseClient(raw, 0));
        assertThrows(IllegalArgumentException.class, () -> new BulkheadCourseClient(raw, 33));
        assertThrows(IllegalArgumentException.class, () -> bulkhead.find(0, BUDGET));
        assertThrows(IllegalArgumentException.class, () -> bulkhead.find(1, Duration.ZERO));
        assertEquals(0, calls.get());
        assertHealthyLookup();
    }

    private void assertHealthyLookup() throws Exception {
        action.set(exchange -> reply(exchange, 200, COURSE));
        assertEquals(new Course(1, "Bulkhead basics"), bulkhead.find(1, BUDGET).orElseThrow());
    }

    private void blockedBody(HttpExchange exchange) throws IOException {
        byte[] body = COURSE.getBytes(StandardCharsets.UTF_8);
        try (exchange) {
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().flush();
            arrived.countDown();
            try {
                if (!releaseBody.await(10, TimeUnit.SECONDS)) throw new IOException("Test release timed out");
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
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
        }
    }
}
