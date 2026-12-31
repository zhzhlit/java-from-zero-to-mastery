package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class CatalogClient implements AutoCloseable {
    record Result(CourseData.Detail detail, boolean degraded) {}
    private record Snapshot(String etag, CourseData.Detail detail) {}

    private final CourseDetailCache local;
    private final ObjectMapper mapper;
    private final HttpClient remote;
    private final URI base;
    private final long budget;
    private final boolean fallback;

    CatalogClient(CourseDetailCache local, ObjectMapper mapper,
                  @Value("${course.catalog.host:127.0.0.1}") String host,
                  @Value("${course.catalog.port:0}") int port,
                  @Value("${course.catalog.budget-ms:2000}") int budgetMillis,
                  @Value("${course.catalog.fallback:false}") boolean fallback) {
        if (port < 0 || port > 65535) throw new IllegalArgumentException("Invalid catalog port");
        if (budgetMillis < 1 || budgetMillis > 30000) throw new IllegalArgumentException("Invalid catalog budget");
        this.local = local;
        this.mapper = mapper;
        if (!host.matches("[A-Za-z0-9.-]+")) throw new IllegalArgumentException("Expected catalog host only");
        this.base = URI.create("http://" + host + ":" + port + "/catalog/courses/");
        if (base.getHost() == null) throw new IllegalArgumentException("Invalid catalog host");
        this.budget = TimeUnit.MILLISECONDS.toNanos(budgetMillis);
        this.fallback = fallback;
        remote = port == 0 ? null : HttpClient.newBuilder().connectTimeout(Duration.ofMillis(500)).build();
    }

    @Override
    public void close() {
        if (remote != null) remote.close();
    }

    Result find(String input) {
        if (remote == null) return new Result(local.find(input), false);
        String code = input.strip().toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z0-9_-]{1,32}")) throw new CourseNotFoundException("Course not found");
        throw new UnsupportedOperationException("Revalidate a matching snapshot without changing retry or fallback");
    }

    private static boolean etagMatches(String sent, String received) {
        throw new UnsupportedOperationException("Compare validated entity tags using the conditional GET rules");
    }
}
