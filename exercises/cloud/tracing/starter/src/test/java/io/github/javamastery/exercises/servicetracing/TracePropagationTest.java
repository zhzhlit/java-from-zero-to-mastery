package io.github.javamastery.exercises.servicetracing;

import brave.Span;
import brave.handler.MutableSpan;
import brave.handler.SpanHandler;
import brave.propagation.TraceContext;
import io.micrometer.tracing.Tracer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.slf4j.MDC;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.annotation.Bean;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete the instrumented HTTP client before enabling these tests")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TracePropagationTest {
    private static final String TRACE = "4bf92f3577b34da6a3ce929d0e0e4736";
    private static final String PARENT = "00f067aa0ba902b7";
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private ServletWebServerApplicationContext gateway;
    private ServletWebServerApplicationContext catalog;
    private CapturedSpans gatewaySpans;
    private CapturedSpans catalogSpans;

    @BeforeAll
    void startTwoRealServers() {
        catalog = start("trace-catalog", "http://127.0.0.1:1");
        try {
            gateway = start("trace-gateway", "http://127.0.0.1:" + catalog.getWebServer().getPort());
            gatewaySpans = gateway.getBean(CapturedSpans.class);
            catalogSpans = catalog.getBean(CapturedSpans.class);
        } catch (RuntimeException | Error error) {
            catalog.close();
            throw error;
        }
    }

    private ServletWebServerApplicationContext start(String name, String baseUrl) {
        return (ServletWebServerApplicationContext) new SpringApplicationBuilder(
                ServiceTracingApplication.class, CaptureConfiguration.class)
                .run("--server.port=0", "--spring.application.name=" + name,
                        "--learning.catalog.base-url=" + baseUrl,
                        "--server.tomcat.threads.max=1", "--server.tomcat.threads.min-spare=1");
    }

    @BeforeEach
    void clearFinishedSpans() {
        gatewaySpans.spans.clear();
        catalogSpans.spans.clear();
    }

    @AfterAll
    void stopBothServersAndClient() {
        try {
            if (gateway != null) gateway.close();
        } finally {
            try {
                if (catalog != null) catalog.close();
            } finally {
                http.close();
            }
        }
    }

    @Test
    void joinsIncomingW3cTraceAndCreatesThreeRelatedSpans() throws Exception {
        var response = get(1, "00-" + TRACE + "-" + PARENT + "-01");
        assertEquals(200, response.statusCode());
        assertEquals("{\"id\":1,\"title\":\"Trace context basics\"}", response.body());
        assertEquals(TRACE, response.headers().firstValue("X-Trace-Id").orElseThrow());
        assertChain(TRACE, PARENT);
    }

    @Test
    void createsNewRootWithoutIncomingContext() throws Exception {
        var response = get(1, null);
        assertEquals(200, response.statusCode());
        String trace = response.headers().firstValue("X-Trace-Id").orElseThrow();
        assertTrue(trace.matches("[0-9a-f]{32}"), trace);
        assertNotEquals("0".repeat(32), trace);
        assertChain(trace, null);
    }

    @Test
    void invalidTraceparentStartsANewTraceInsteadOfFailingTheRequest() throws Exception {
        for (String invalid : List.of("not-a-traceparent", "00-" + "0".repeat(32) + "-" + PARENT + "-01")) {
            var response = get(1, invalid);
            assertEquals(200, response.statusCode());
            String trace = response.headers().firstValue("X-Trace-Id").orElseThrow();
            assertTrue(trace.matches("[0-9a-f]{32}"), trace);
            assertChain(trace, null);
            clearFinishedSpans();
        }
    }

    @Test
    void sequentialRequestsDoNotInheritPreviousWorkerContext() throws Exception {
        get(1, "00-" + TRACE + "-" + PARENT + "-01");
        assertChain(TRACE, PARENT);
        clearFinishedSpans();
        var next = get(1, null);
        String nextTrace = next.headers().firstValue("X-Trace-Id").orElseThrow();
        assertNotEquals(TRACE, nextTrace);
        assertChain(nextTrace, null);
        assertNull(gateway.getBean(Tracer.class).currentSpan());
        assertNull(MDC.get("traceId"));
        assertNull(MDC.get("spanId"));
    }

    @Test
    void incomingUnsampledContextRemainsAContextWithoutFinishedSampledSpans() throws Exception {
        var response = get(1, "00-" + TRACE + "-" + PARENT + "-00");
        assertEquals(200, response.statusCode());
        assertEquals(TRACE, response.headers().firstValue("X-Trace-Id").orElseThrow());
        await().during(Duration.ofMillis(500)).atMost(Duration.ofSeconds(3)).untilAsserted(() -> {
            assertTrue(gatewaySpans.spans.isEmpty());
            assertTrue(catalogSpans.spans.isEmpty());
        });
    }

    @Test
    void downstreamNotFoundRemains404AndFinishesTheTrace() throws Exception {
        assertEquals(404, get(999, "00-" + TRACE + "-" + PARENT + "-01").statusCode());
        assertChain(TRACE, PARENT);
        clearFinishedSpans();
        var next = get(1, null);
        assertEquals(200, next.statusCode());
        assertChain(next.headers().firstValue("X-Trace-Id").orElseThrow(), null);
    }

    private HttpResponse<String> get(long id, String traceparent) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"
                + gateway.getWebServer().getPort() + "/api/learning/" + id)).timeout(Duration.ofSeconds(5));
        if (traceparent != null) request.header("traceparent", traceparent);
        return http.send(request.GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private void assertChain(String trace, String parent) {
        await().pollInterval(Duration.ofMillis(20)).atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertEquals(2, gatewaySpans.spans.size(), gatewaySpans.spans.toString());
            assertEquals(1, catalogSpans.spans.size(), catalogSpans.spans.toString());
            var server = gatewaySpans.only(Span.Kind.SERVER);
            var client = gatewaySpans.only(Span.Kind.CLIENT);
            var downstream = catalogSpans.only(Span.Kind.SERVER);
            for (var span : List.of(server, client, downstream)) assertEquals(trace, span.traceId());
            assertEquals(parent, server.parentId());
            assertEquals(server.id(), client.parentId());
            assertEquals(client.id(), downstream.parentId());
            assertEquals(3, List.of(server.id(), client.id(), downstream.id()).stream().distinct().count());
        });
    }

    record FinishedSpan(String traceId, String id, String parentId, Span.Kind kind) {
    }

    static class CapturedSpans extends SpanHandler {
        final List<FinishedSpan> spans = new CopyOnWriteArrayList<>();

        @Override
        public boolean end(TraceContext context, MutableSpan span, Cause cause) {
            spans.add(new FinishedSpan(span.traceId(), span.id(), span.parentId(), span.kind()));
            return true;
        }

        FinishedSpan only(Span.Kind kind) {
            var matches = spans.stream().filter(span -> span.kind() == kind).toList();
            assertEquals(1, matches.size(), spans.toString());
            return matches.get(0);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class CaptureConfiguration {
        @Bean
        CapturedSpans capturedSpans() {
            return new CapturedSpans();
        }
    }
}
