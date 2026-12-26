package io.github.javamastery.flagship.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@org.junit.jupiter.api.Disabled("Enable catalog probes without exposing management details")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogHealthTest {
    @Autowired TestRestTemplate http;

    @Test
    void publishesLivenessAndReadinessWithoutDetails() {
        for (String probe : new String[] {"liveness", "readiness"}) {
            var response = http.getForEntity("/actuator/health/" + probe, JsonNode.class);
            assertEquals(200, response.getStatusCode().value());
            assertEquals("UP", response.getBody().path("status").asText());
            assertFalse(response.getBody().has("components"));
            assertFalse(response.getBody().has("details"));
        }
    }

    @Test
    void doesNotPublishEnvironmentOrConfiguration() {
        for (String endpoint : new String[] {"env", "configprops"}) {
            assertEquals(404, http.getForEntity("/actuator/" + endpoint, String.class).getStatusCode().value());
        }
    }
}
