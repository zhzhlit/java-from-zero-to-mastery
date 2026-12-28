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
        long deadline = System.nanoTime() + budget;
        var request = HttpRequest.newBuilder(base.resolve(code))
                .header("Accept", "application/json").GET().build();
        try {
            var response = fetch(request, deadline);
            long backoff = TimeUnit.MILLISECONDS.toNanos(50);
            if (response.statusCode() == 503 && response.headers().firstValue("Retry-After").isEmpty()
                    && deadline - System.nanoTime() > backoff) {
                TimeUnit.NANOSECONDS.sleep(backoff);
                response = fetch(request, deadline);
            }
            return switch (response.statusCode()) {
                case 200 -> new Result(decode(code, response.body()), false);
                case 404 -> throw new CourseNotFoundException("Course not found");
                case 502, 503, 504 -> unavailable(code, new IOException("Catalog HTTP " + response.statusCode()));
                default -> throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unexpected catalog status");
            };
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catalog interrupted", interrupted);
        } catch (TimeoutException | ExecutionException failure) {
            return unavailable(code, failure);
        }
    }

    private HttpResponse<byte[]> fetch(HttpRequest request, long deadline)
            throws InterruptedException, TimeoutException, ExecutionException {
        if (Thread.interrupted()) throw new InterruptedException();
        if (deadline - System.nanoTime() <= 0) throw new TimeoutException();
        var pending = remote.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray());
        try {
            // Waiting on the body future also covers a server that stalls after sending headers.
            var response = pending.get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
            if (deadline - System.nanoTime() <= 0) throw new TimeoutException();
            return response;
        } catch (TimeoutException | InterruptedException failure) {
            pending.cancel(true);
            throw failure;
        }
    }

    private CourseData.Detail decode(String code, byte[] body) {
        try {
            var detail = mapper.readValue(body, CourseData.Detail.class);
            if (detail == null || !code.equals(detail.code()) || detail.title() == null
                    || detail.level() == null || detail.lessons() == null) {
                throw new IOException("Incomplete or mismatched catalog detail");
            }
            return detail;
        } catch (IOException invalid) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Invalid catalog response", invalid);
        }
    }

    private Result unavailable(String code, Exception failure) {
        if (fallback) {
            try {
                return new Result(local.find(code), true);
            } catch (CourseNotFoundException missing) {
                // The local snapshot cannot prove that a remote course is absent.
                failure.addSuppressed(missing);
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catalog unavailable", failure);
    }
}
