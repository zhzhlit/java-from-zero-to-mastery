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
        throw new UnsupportedOperationException("Fetch the matching course and distinguish 404 from 503");
    }
}
