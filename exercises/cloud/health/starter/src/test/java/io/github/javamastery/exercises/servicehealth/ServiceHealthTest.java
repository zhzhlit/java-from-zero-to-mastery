package io.github.javamastery.exercises.servicehealth;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.AvailabilityChangeEvent;
import org.springframework.boot.availability.LivenessState;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(classes = ServiceHealthApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Disabled("完成就绪状态切换并解释探针配置后启用")
class ServiceHealthTest {
    @Autowired
    private TestRestTemplate http;
    @Autowired
    private TrafficReadiness readiness;
    @Autowired
    private ApplicationContext context;
    @Autowired
    private ApplicationAvailability availability;

    @AfterEach
    void restoreAvailability() {
        AvailabilityChangeEvent.publish(context, LivenessState.CORRECT);
        AvailabilityChangeEvent.publish(context, ReadinessState.ACCEPTING_TRAFFIC);
    }

    @Test
    void readyApplicationExposesHealthyProbes() {
        assertEquals(LivenessState.CORRECT, availability.getLivenessState());
        assertEquals(ReadinessState.ACCEPTING_TRAFFIC, availability.getReadinessState());
        assertProbe("liveness", HttpStatus.OK, "UP");
        assertProbe("readiness", HttpStatus.OK, "UP");
    }

    @Test
    void refusingTrafficDoesNotBreakLivenessOrBlockDirectBusinessRequests() {
        readiness.refuseTraffic();
        assertEquals(ReadinessState.REFUSING_TRAFFIC, availability.getReadinessState());
        assertProbe("readiness", HttpStatus.SERVICE_UNAVAILABLE, "OUT_OF_SERVICE");
        assertProbe("liveness", HttpStatus.OK, "UP");
        var response = http.getForEntity("/api/courses", JsonNode.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().get(0).path("id").asLong());
    }

    @Test
    void trafficCanBeAcceptedAgainAndRepeatedStateEventsAreHarmless() {
        readiness.refuseTraffic();
        readiness.refuseTraffic();
        assertProbe("readiness", HttpStatus.SERVICE_UNAVAILABLE, "OUT_OF_SERVICE");
        readiness.acceptTraffic();
        readiness.acceptTraffic();
        assertProbe("readiness", HttpStatus.OK, "UP");
        assertEquals(ReadinessState.ACCEPTING_TRAFFIC, availability.getReadinessState());
    }

    @Test
    void livenessAndReadinessRemainIndependentGroups() {
        AvailabilityChangeEvent.publish(context, LivenessState.BROKEN);
        assertProbe("liveness", HttpStatus.SERVICE_UNAVAILABLE, "DOWN");
        assertProbe("readiness", HttpStatus.OK, "UP");
        assertEquals(ReadinessState.ACCEPTING_TRAFFIC, availability.getReadinessState());
    }

    @Test
    void healthResponsesHideComponentDetails() {
        for (String path : new String[]{"/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness"}) {
            var response = http.getForEntity(path, JsonNode.class);
            assertEquals(HttpStatus.OK, response.getStatusCode());
            var body = response.getBody();
            assertNotNull(body);
            assertEquals("UP", body.path("status").asText());
            assertFalse(body.has("components"));
            assertFalse(body.has("details"));
        }
    }

    @Test
    void sensitiveActuatorsAndPublicStateMutationAreNotExposed() {
        for (String endpoint : new String[]{"env", "beans", "heapdump", "configprops", "metrics", "shutdown"}) {
            assertEquals(HttpStatus.NOT_FOUND,
                    http.getForEntity("/actuator/" + endpoint, String.class).getStatusCode());
        }
        assertEquals(HttpStatus.NOT_FOUND, http.postForEntity("/actuator/shutdown", null, String.class).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, http.postForEntity("/api/readiness", null, String.class).getStatusCode());
    }

    private void assertProbe(String group, HttpStatus status, String health) {
        var response = http.getForEntity("/actuator/health/" + group, JsonNode.class);
        assertEquals(status, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(health, response.getBody().path("status").asText());
    }
}
