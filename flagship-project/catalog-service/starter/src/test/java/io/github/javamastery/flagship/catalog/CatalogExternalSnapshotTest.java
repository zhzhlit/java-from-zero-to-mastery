package io.github.javamastery.flagship.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.junit.jupiter.api.Assertions.*;

@Disabled("Implement configured catalog snapshots first")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogExternalSnapshotTest {
    @DynamicPropertySource
    static void catalogPath(DynamicPropertyRegistry properties) throws IOException {
        String file = new ClassPathResource("catalog-external-fixture.json").getFile().getAbsolutePath();
        properties.add("course.catalog.snapshot-file", () -> file);
    }

    @Autowired TestRestTemplate http;

    @Test
    void usesOnlyTheConfiguredSnapshotAndHonorsItsConditionalRequest() {
        String path = "/catalog/courses/custom";
        var current = http.getForEntity(path, JsonNode.class);
        assertEquals(HttpStatus.OK, current.getStatusCode());
        assertNotNull(current.getBody());
        assertEquals("From a file", current.getBody().path("title").asText());
        assertEquals(30, current.getBody().at("/lessons/0/durationMinutes").asInt());
        String tag = current.getHeaders().getETag();
        assertNotNull(tag);

        var headers = new HttpHeaders();
        headers.setIfNoneMatch(tag);
        var repeated = http.exchange(path, HttpMethod.GET, new HttpEntity<Void>(headers), String.class);
        assertEquals(HttpStatus.NOT_MODIFIED, repeated.getStatusCode());
        assertEquals(tag, repeated.getHeaders().getETag());
        assertNull(repeated.getBody());
        assertEquals(HttpStatus.NOT_FOUND,
                http.getForEntity("/catalog/courses/JAVA-CORE", String.class).getStatusCode());
    }
}
