package io.github.javamastery.exercises.serviceresilience;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public final class CircuitBreakingCourseClient {
    private final BulkheadCourseClient delegate;
    private final CircuitBreaker circuitBreaker;

    public CircuitBreakingCourseClient(BulkheadCourseClient delegate, CircuitBreaker circuitBreaker) {
        this.delegate = Objects.requireNonNull(delegate);
        this.circuitBreaker = Objects.requireNonNull(circuitBreaker);
    }

    public Optional<Course> find(long id, Duration budget) throws IOException, InterruptedException {
        try {
            return circuitBreaker.executeCallable(() -> delegate.find(id, budget));
        } catch (IOException | InterruptedException | RuntimeException error) {
            throw error;
        } catch (Exception error) {
            throw new IOException("Unexpected circuit-protected lookup failure", error);
        }
    }
}
