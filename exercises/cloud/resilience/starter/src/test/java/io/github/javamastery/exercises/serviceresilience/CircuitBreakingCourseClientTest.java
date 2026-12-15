package io.github.javamastery.exercises.serviceresilience;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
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

@org.junit.jupiter.api.Disabled("Complete circuit breaker decoration before enabling these tests")
@Timeout(15)
class CircuitBreakingCourseClientTest {
    private static final String COURSE = "{\"id\":1,\"title\":\"Circuit breaker basics\"}";
    private static final Duration BUDGET = Duration.ofSeconds(5);
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicReference<HttpHandler> action = new AtomicReference<>();
    private final CountDownLatch arrived = new CountDownLatch(1);
    private final CountDownLatch releaseBody = new CountDownLatch(1);
    private final List<CircuitBreaker.State> states = new CopyOnWriteArrayList<>();
    private final MutableClock clock = new MutableClock();
    private HttpServer server;
    private ExecutorService executor;
    private BoundedCourseClient raw;
    private CircuitBreaker breaker;
    private CircuitBreakingCourseClient client;

    @BeforeEach
    void startRealServerAndLibraryBreaker() throws Exception {
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(executor);
        action.set(exchange -> reply(exchange, 200, COURSE));
        server.createContext("/api/courses/", exchange -> {
            calls.incrementAndGet();
            action.get().handle(exchange);
        });
        server.start();
        raw = new BoundedCourseClient(URI.create("http://127.0.0.1:" + server.getAddress().getPort()),
                3, Duration.ofSeconds(3), Duration.ZERO);
        raw.find(1, BUDGET).orElseThrow();
        calls.set(0);
        breaker = CatalogCircuitBreakers.create("catalog-test", clock);
        breaker.getEventPublisher().onStateTransition(event -> states.add(event.getStateTransition().getToState()));
        client = new CircuitBreakingCourseClient(new BulkheadCourseClient(raw, 2), breaker);
    }

    @AfterEach
    void closeOwnedResources() {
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

    private void openCircuit() throws Exception {
        action.set(exchange -> reply(exchange, 503, "busy"));
        assertEquals(503, assertThrows(HttpStatusException.class, () -> client.find(1, BUDGET)).status());
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
        assertEquals(1, breaker.getMetrics().getNumberOfFailedCalls());
        assertThrows(HttpStatusException.class, () -> client.find(1, BUDGET));
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());
        assertEquals(6, calls.get());
    }

    @Test
    void countsLogicalFailuresInsteadOfIndividualHttpRetries() throws Exception {
        openCircuit();
        assertEquals(List.of(CircuitBreaker.State.OPEN), states);
    }

    @Test
    void openCircuitRejectsWithoutSendingOrCountingAnotherFailure() throws Exception {
        openCircuit();
        int failed = breaker.getMetrics().getNumberOfFailedCalls();
        assertThrows(CallNotPermittedException.class, () -> client.find(1, BUDGET));
        assertEquals(6, calls.get());
        assertEquals(failed, breaker.getMetrics().getNumberOfFailedCalls());
        assertEquals(1, breaker.getMetrics().getNumberOfNotPermittedCalls());
    }

    @Test
    void nextCallAfterCooldownProbesThenClosesWithoutForcedTransitions() throws Exception {
        openCircuit();
        action.set(exchange -> reply(exchange, 200, COURSE));
        clock.advance(CatalogCircuitBreakers.OPEN_WAIT);
        assertThrows(CallNotPermittedException.class, () -> client.find(1, BUDGET));
        clock.advance(Duration.ofMillis(1));
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());
        assertTrue(client.find(1, BUDGET).isPresent());
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
        assertEquals(List.of(CircuitBreaker.State.OPEN, CircuitBreaker.State.HALF_OPEN, CircuitBreaker.State.CLOSED), states);
        assertEquals(7, calls.get());
    }

    @Test
    void failedHalfOpenProbeReopensAndRejectsAgain() throws Exception {
        openCircuit();
        clock.advance(CatalogCircuitBreakers.OPEN_WAIT.plusMillis(1));
        assertThrows(HttpStatusException.class, () -> client.find(1, BUDGET));
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());
        assertEquals(9, calls.get());
        assertThrows(CallNotPermittedException.class, () -> client.find(1, BUDGET));
        assertEquals(9, calls.get());
        assertTrue(states.contains(CircuitBreaker.State.HALF_OPEN));
    }

    @Test
    void halfOpenAllowsOnlyOneProbeInFlight() throws Exception {
        openCircuit();
        clock.advance(CatalogCircuitBreakers.OPEN_WAIT.plusMillis(1));
        action.set(this::blockedBody);
        var probe = executor.submit(() -> client.find(1, BUDGET));
        assertTrue(arrived.await(2, TimeUnit.SECONDS));
        assertEquals(CircuitBreaker.State.HALF_OPEN, breaker.getState());
        assertThrows(CallNotPermittedException.class, () -> client.find(1, BUDGET));
        assertEquals(7, calls.get());
        releaseBody.countDown();
        assertTrue(probe.get(3, TimeUnit.SECONDS).isPresent());
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
    }

    @Test
    void notFoundIsABusinessResultNotAnAvailabilityFailure() throws Exception {
        action.set(exchange -> reply(exchange, 404, "missing"));
        assertTrue(client.find(999, BUDGET).isEmpty());
        assertTrue(client.find(999, BUDGET).isEmpty());
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
        assertEquals(2, breaker.getMetrics().getNumberOfSuccessfulCalls());
        assertEquals(0, breaker.getMetrics().getNumberOfFailedCalls());
    }

    @Test
    void localBulkheadRejectionsAreIgnoredRatherThanCountedAsSuccess() throws Exception {
        client = new CircuitBreakingCourseClient(new BulkheadCourseClient(raw, 1), breaker);
        action.set(this::blockedBody);
        var admitted = executor.submit(() -> client.find(1, BUDGET));
        assertTrue(arrived.await(2, TimeUnit.SECONDS));
        for (int index = 0; index < 3; index++) assertThrows(BulkheadFullException.class, () -> client.find(1, BUDGET));
        assertEquals(1, calls.get());
        assertEquals(0, breaker.getMetrics().getNumberOfBufferedCalls());
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
        releaseBody.countDown();
        assertTrue(admitted.get(3, TimeUnit.SECONDS).isPresent());
        assertEquals(1, breaker.getMetrics().getNumberOfSuccessfulCalls());
    }

    @Test
    void wholeCallBudgetFailureIsNotAutomaticallyADownstreamFailure() {
        action.set(this::blockedBody);
        assertThrows(BudgetExceededException.class, () -> client.find(1, Duration.ofMillis(500)));
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
        assertEquals(0, breaker.getMetrics().getNumberOfBufferedCalls());
    }

    @Test
    void callerInterruptionIsIgnoredAndNotTranslated() throws Exception {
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
            assertTrue(arrived.await(2, TimeUnit.SECONDS));
            caller.interrupt();
            caller.join(3000);
            assertFalse(caller.isAlive());
            assertInstanceOf(InterruptedException.class, failure.get());
            assertEquals(0, breaker.getMetrics().getNumberOfBufferedCalls());
            assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
        } finally {
            releaseBody.countDown();
            caller.interrupt();
            caller.join(3000);
        }
    }

    @Test
    void invalidArgumentsDoNotCountAsSuccessfulOrFailedCalls() {
        assertThrows(IllegalArgumentException.class, () -> client.find(0, BUDGET));
        assertThrows(IllegalArgumentException.class, () -> client.find(1, Duration.ZERO));
        assertEquals(0, calls.get());
        assertEquals(0, breaker.getMetrics().getNumberOfBufferedCalls());
    }

    @Test
    void ignoredHalfOpenAttemptReturnsItsProbePermission() throws Exception {
        openCircuit();
        clock.advance(CatalogCircuitBreakers.OPEN_WAIT.plusMillis(1));
        assertThrows(IllegalArgumentException.class, () -> client.find(0, BUDGET));
        assertEquals(CircuitBreaker.State.HALF_OPEN, breaker.getState());
        action.set(exchange -> reply(exchange, 200, COURSE));
        assertTrue(client.find(1, BUDGET).isPresent());
        assertEquals(CircuitBreaker.State.CLOSED, breaker.getState());
    }

    @Test
    void separateBreakersDoNotShareOpenState() throws Exception {
        openCircuit();
        action.set(exchange -> reply(exchange, 200, COURSE));
        var otherBreaker = CatalogCircuitBreakers.create("other-catalog", clock);
        var other = new CircuitBreakingCourseClient(new BulkheadCourseClient(raw, 2), otherBreaker);
        assertTrue(other.find(1, BUDGET).isPresent());
        assertEquals(CircuitBreaker.State.CLOSED, otherBreaker.getState());
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());
    }

    @Test
    void http500AndInvalidJsonAreRecordedFailures() {
        action.set(exchange -> reply(exchange, 500, "failed"));
        assertEquals(500, assertThrows(HttpStatusException.class, () -> client.find(1, BUDGET)).status());
        action.set(exchange -> reply(exchange, 200, "invalid-json"));
        assertThrows(IOException.class, () -> client.find(1, BUDGET));
        assertEquals(CircuitBreaker.State.OPEN, breaker.getState());
        assertEquals(2, calls.get());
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

    static final class MutableClock extends Clock {
        private final AtomicReference<Instant> now;
        private final ZoneId zone;

        MutableClock() {
            this(new AtomicReference<>(Instant.EPOCH), ZoneOffset.UTC);
        }

        private MutableClock(AtomicReference<Instant> now, ZoneId zone) {
            this.now = now;
            this.zone = zone;
        }

        void advance(Duration duration) {
            now.updateAndGet(value -> value.plus(duration));
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MutableClock(now, java.util.Objects.requireNonNull(zone));
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    }
}
