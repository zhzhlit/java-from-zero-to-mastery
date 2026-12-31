package io.github.javamastery.flagship.catalog;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

@Disabled("Enable ETag revalidation for the catalog routes after implementing course details")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogConditionalGetTest {
    private static final String CORE = "/catalog/courses/JAVA-CORE";

    @Autowired TestRestTemplate http;

    @Test
    void matchingTagRevalidatesWithoutSendingTheBody() {
        var original = http.getForEntity(CORE, String.class);
        assertEquals(HttpStatus.OK, original.getStatusCode());
        assertNotNull(original.getBody());
        String tag = original.getHeaders().getETag();
        assertNotNull(tag);
        assertTrue(tag.startsWith("W/"));

        var repeated = conditional("/catalog/courses/java-core", tag);

        assertEquals(HttpStatus.NOT_MODIFIED, repeated.getStatusCode());
        assertEquals(tag, repeated.getHeaders().getETag());
        assertNull(repeated.getBody());
    }

    @Test
    void aTagFromAnotherCourseDoesNotHideTheCurrentBody() {
        String otherTag = http.getForEntity("/catalog/courses/JAVA-BASICS", String.class).getHeaders().getETag();
        assertNotNull(otherTag);

        var result = conditional(CORE, otherTag);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        String currentTag = result.getHeaders().getETag();
        assertNotNull(currentTag);
        assertNotEquals(otherTag, currentTag);
        assertNotNull(result.getBody());
        assertTrue(result.getBody().contains("JAVA-CORE"));
    }

    @Test
    void missingResourcesAndHealthKeepTheirOriginalSemantics() {
        var missing = conditional("/catalog/courses/unknown", "*");
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
        assertNull(missing.getHeaders().getETag());

        var health = conditional("/actuator/health", "*");
        assertEquals(HttpStatus.OK, health.getStatusCode());
        assertNull(health.getHeaders().getETag());
    }

    private ResponseEntity<String> conditional(String path, String tag) {
        var headers = new HttpHeaders();
        headers.setIfNoneMatch(tag);
        return http.exchange(path, HttpMethod.GET, new HttpEntity<Void>(headers), String.class);
    }
}
