package io.github.javamastery.flagship.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@org.junit.jupiter.api.Disabled("Verify catalog outages with login enabled")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:catalog-dispatch", "course.stats.enabled=false",
        "course.login.enabled=true", "course.alice.password=first-test", "course.bob.password=second-test"
})
class CatalogErrorDispatchTest {
    @Autowired TestRestTemplate http;
    @MockBean CatalogClient catalog;

    @Test
    void publicOutageIsNotAnAuthenticationFailure() {
        when(catalog.find("JAVA-CORE")).thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        String path = "/api/courses/JAVA-CORE";
        assertEquals(503, http.getForEntity(path, String.class).getStatusCode().value());
        assertEquals(401, http.getForEntity("/error", String.class).getStatusCode().value());
        assertEquals(401, http.getForEntity(path + "/progress", String.class).getStatusCode().value());
    }
}
