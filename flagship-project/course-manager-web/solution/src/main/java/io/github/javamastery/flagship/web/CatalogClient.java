package io.github.javamastery.flagship.web;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
class CatalogClient {
    private final CourseDetailCache local;
    private final RestClient remote;

    CatalogClient(CourseDetailCache local, @Value("${course.catalog.port:0}") int port) {
        if (port < 0 || port > 65535) throw new IllegalArgumentException("Invalid catalog port");
        this.local = local;
        if (port == 0) {
            remote = null;
            return;
        }
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(500)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(2));
        remote = RestClient.builder().baseUrl("http://127.0.0.1:" + port)
                .requestFactory(factory).build();
    }

    CourseData.Detail find(String input) {
        if (remote == null) return local.find(input);
        String code = input.strip().toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z0-9_-]{1,32}")) throw new CourseNotFoundException("Course not found");
        try {
            var response = remote.get().uri("/catalog/courses/{code}", code)
                    .retrieve().toEntity(CourseData.Detail.class);
            var detail = response.getBody();
            if (response.getStatusCode().value() != 200 || detail == null || !code.equals(detail.code())
                    || detail.title() == null || detail.level() == null || detail.lessons() == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Invalid catalog response");
            }
            return detail;
        } catch (HttpClientErrorException.NotFound missing) {
            throw new CourseNotFoundException("Course not found");
        } catch (RestClientException failure) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catalog unavailable", failure);
        }
    }
}
