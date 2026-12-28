package io.github.javamastery.flagship.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@org.junit.jupiter.api.Disabled("Implement CatalogController.detail")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogApiTest {
    @Autowired TestRestTemplate http;

    @Test
    void publicSnapshotHasOrderedLessonsAndNoProgress() {
        var body = http.getForObject("/catalog/courses/java-core", JsonNode.class);
        assertEquals(4, body.size());
        assertEquals("JAVA-CORE", body.get("code").asText());
        assertEquals("Java 核心综合复盘", body.get("title").asText());
        assertEquals("CORE", body.get("level").asText());
        assertEquals(3, body.get("lessons").size());
        assertEquals("core-oop", body.at("/lessons/0/id").asText());
        assertEquals(75, body.at("/lessons/1/durationMinutes").asInt());
    }

    @Test
    void unknownCourseAndProgressAreNotPublished() {
        assertEquals(404, http.getForEntity("/catalog/courses/unknown", String.class).getStatusCode().value());
        assertEquals(404, http.getForEntity("/catalog/courses/JAVA-CORE/progress", String.class).getStatusCode().value());
    }
}
