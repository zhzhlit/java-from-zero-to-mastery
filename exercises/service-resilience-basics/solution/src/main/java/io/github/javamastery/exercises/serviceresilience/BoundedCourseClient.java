package io.github.javamastery.exercises.serviceresilience;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class BoundedCourseClient implements AutoCloseable {
    private final URI baseUrl;
    private final int maxAttempts;
    private final long attemptNanos;
    private final long backoffNanos;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http;

    public BoundedCourseClient(URI baseUrl, int maxAttempts, Duration attemptTimeout, Duration backoff) {
        this.baseUrl = Objects.requireNonNull(baseUrl);
        if (maxAttempts < 1 || maxAttempts > 5) throw new IllegalArgumentException("Attempts must be between 1 and 5");
        this.maxAttempts = maxAttempts;
        attemptNanos = positiveNanos(attemptTimeout);
        Objects.requireNonNull(backoff);
        if (backoff.isNegative() || backoff.compareTo(Duration.ofSeconds(30)) > 0) {
            throw new IllegalArgumentException("Backoff must be between zero and 30 seconds");
        }
        backoffNanos = backoff.toNanos();
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    public Optional<Course> find(long id, Duration budget) throws IOException, InterruptedException {
        if (id <= 0) throw new IllegalArgumentException("Course ID must be positive");
        long budgetNanos = positiveNanos(budget);
        long started = System.nanoTime();
        for (int attempt = 1; ; attempt++) {
            if (Thread.interrupted()) throw new InterruptedException("Lookup interrupted");
            requireRemaining(started, budgetNanos);
            var request = HttpRequest.newBuilder(baseUrl.resolve("/api/courses/" + id)).GET().build();
            long attemptStarted = System.nanoTime();
            var future = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> response;
            long remaining = budgetNanos - (System.nanoTime() - started);
            long attemptRemaining = attemptNanos - (System.nanoTime() - attemptStarted);
            boolean budgetLimited = remaining <= attemptRemaining;
            try {
                long wait = Math.min(remaining, attemptRemaining);
                if (wait <= 0) throw new TimeoutException("No response wait remaining");
                response = future.get(wait, TimeUnit.NANOSECONDS);
            } catch (TimeoutException error) {
                future.cancel(true);
                HttpTimeoutException timeout = budgetLimited
                        ? new BudgetExceededException("Lookup budget exceeded")
                        : new HttpTimeoutException("Attempt timeout exceeded");
                timeout.initCause(error);
                throw timeout;
            } catch (InterruptedException error) {
                future.cancel(true);
                throw error;
            } catch (ExecutionException error) {
                if (error.getCause() instanceof IOException io) throw io;
                throw new IOException("Catalog request failed", error.getCause());
            }
            requireRemaining(started, budgetNanos);
            if (response.statusCode() == 200) {
                Course course = json.readValue(response.body(), Course.class);
                if (course == null || course.id() != id || course.title() == null || course.title().isBlank()) {
                    throw new IOException("Invalid catalog course");
                }
                requireRemaining(started, budgetNanos);
                return Optional.of(course);
            }
            if (response.statusCode() == 404) return Optional.empty();
            if (!shouldRetry(response.statusCode(), attempt)) {
                throw new HttpStatusException(response.statusCode());
            }
            // The same monotonic budget covers all attempts and their backoff.
            if (requireRemaining(started, budgetNanos) <= backoffNanos) {
                throw new BudgetExceededException("Insufficient budget for retry backoff");
            }
            TimeUnit.NANOSECONDS.sleep(backoffNanos);
        }
    }

    private boolean shouldRetry(int status, int attempt) {
        return status == 503 && attempt < maxAttempts;
    }

    private static long requireRemaining(long started, long budgetNanos) throws BudgetExceededException {
        long remaining = budgetNanos - (System.nanoTime() - started);
        if (remaining <= 0) throw new BudgetExceededException("Lookup budget exceeded");
        return remaining;
    }

    private static long positiveNanos(Duration value) {
        Objects.requireNonNull(value);
        if (value.isZero() || value.isNegative() || value.compareTo(Duration.ofSeconds(30)) > 0) {
            throw new IllegalArgumentException("Timeout must be positive and at most 30 seconds");
        }
        return value.toNanos();
    }

    @Override
    public void close() {
        http.close();
    }
}
