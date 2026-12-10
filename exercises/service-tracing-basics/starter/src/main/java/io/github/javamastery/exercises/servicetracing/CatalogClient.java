package io.github.javamastery.exercises.servicetracing;

import jakarta.annotation.PreDestroy;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class CatalogClient {
    private final HttpClient http;
    private final RestClient client;

    public CatalogClient(RestClient.Builder builder, @Value("${learning.catalog.base-url}") String baseUrl) {
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(2));
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public Course find(long id) {
        try {
            Course course = client.get().uri("/api/catalog/{id}", id).retrieve().body(Course.class);
            if (course == null) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty catalog response");
            return course;
        } catch (HttpClientErrorException.NotFound error) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found", error);
        } catch (RestClientException error) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Catalog unavailable", error);
        }
    }

    @PreDestroy
    void close() {
        http.close();
    }
}
