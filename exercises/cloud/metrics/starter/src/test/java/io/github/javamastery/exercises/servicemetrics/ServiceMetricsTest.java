package io.github.javamastery.exercises.servicemetrics;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "management.server.port=0")
@AutoConfigureObservability
@org.junit.jupiter.api.Disabled("Complete metrics instrumentation before enabling tests")
class ServiceMetricsTest {
    @LocalServerPort int businessPort;
    @LocalManagementPort int managementPort;
    @Autowired TestRestTemplate http;
    @Autowired MeterRegistry registry;
    @Autowired Environment environment;

    private String url(int port, String path) {
        return "http://127.0.0.1:" + port + path;
    }

    @Test
    void businessAndManagementServersAreIsolated() {
        assertNotEquals(businessPort, managementPort);
        assertEquals("127.0.0.1", environment.getProperty("server.address"));
        assertEquals("127.0.0.1", environment.getProperty("management.server.address"));
        assertEquals(404, http.getForEntity(url(businessPort, "/actuator/prometheus"), String.class).getStatusCode().value());
        assertEquals(404, http.getForEntity(url(managementPort, "/api/courses/1"), String.class).getStatusCode().value());
    }

    @Test
    void exportsRealPrometheusBusinessAndJvmMetrics() {
        http.getForEntity(url(businessPort, "/api/courses/1"), String.class);
        var headers = new HttpHeaders();
        headers.set(HttpHeaders.ACCEPT, "text/plain; version=0.0.4");
        var response = http.exchange(url(managementPort, "/actuator/prometheus"), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);
        assertEquals(200, response.getStatusCode().value(), () -> response.getHeaders() + " " + response.getBody());
        assertTrue(response.getHeaders().getContentType().toString().startsWith("text/plain"));
        assertTrue(response.getBody().contains("learning_course_lookup_seconds_count"));
        assertTrue(response.getBody().contains("jvm_memory_used_bytes"));
        assertTrue(response.getBody().contains("http_server_requests_seconds_count"));
    }

    @Test
    void sensitiveEndpointsRemainHiddenOnBothPorts() {
        for (int port : new int[]{businessPort, managementPort}) {
            for (String endpoint : List.of("env", "heapdump", "configprops", "metrics", "shutdown")) {
                assertEquals(404, http.getForEntity(url(port, "/actuator/" + endpoint), String.class).getStatusCode().value());
            }
        }
    }

    @Test
    void httpMetricsUseTheRouteTemplateNotCourseIds() {
        http.getForEntity(url(businessPort, "/api/courses/1?user=private-user"), String.class);
        http.getForEntity(url(businessPort, "/api/courses/2?user=another-user"), String.class);
        await().atMost(Duration.ofSeconds(3)).untilAsserted(() -> {
            var timer = registry.find("http.server.requests").tags("uri", "/api/courses/{id}", "status", "200").timer();
            assertNotNull(timer);
            assertTrue(timer.count() >= 2);
        });
        registry.find("http.server.requests").meters().forEach(meter -> meter.getId().getTags().forEach(tag -> {
            assertFalse(tag.getValue().contains("private-user"));
            assertFalse(tag.getValue().contains("another-user"));
            if (tag.getKey().equals("uri")) {
                assertFalse(tag.getValue().equals("/api/courses/1"));
                assertFalse(tag.getValue().equals("/api/courses/2"));
            }
        }));
    }

    @Test
    void missingCourseRemains404AndRecordsMissingOutcome() {
        long before = registry.get("learning.course.lookup").tag("outcome", "missing").timer().count();
        assertEquals(404, http.getForEntity(url(businessPort, "/api/courses/999"), String.class).getStatusCode().value());
        assertEquals(before + 1, registry.get("learning.course.lookup").tag("outcome", "missing").timer().count());
    }

    @Test
    void managementProbesStaySeparateAndHideDetails() {
        for (String probe : List.of("liveness", "readiness")) {
            var response = http.getForEntity(url(managementPort, "/actuator/health/" + probe), String.class);
            assertEquals(200, response.getStatusCode().value());
            assertEquals("{\"status\":\"UP\"}", response.getBody());
        }
        assertEquals(404, http.getForEntity(url(businessPort, "/actuator/health"), String.class).getStatusCode().value());
    }

    @Test
    void recordsSuccessfulHttpLookupWithoutChangingPayload() {
        long before = registry.get("learning.course.lookup").tag("outcome", "found").timer().count();
        var response = http.getForEntity(url(businessPort, "/api/courses/1"), Course.class);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(new Course(1, "Metrics basics"), response.getBody());
        assertEquals(before + 1, registry.get("learning.course.lookup").tag("outcome", "found").timer().count());
    }
}
