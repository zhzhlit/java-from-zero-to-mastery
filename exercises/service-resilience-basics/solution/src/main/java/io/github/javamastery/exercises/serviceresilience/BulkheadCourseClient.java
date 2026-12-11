package io.github.javamastery.exercises.serviceresilience;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Semaphore;

public final class BulkheadCourseClient {
    private final BoundedCourseClient delegate;
    private final Semaphore permits;

    public BulkheadCourseClient(BoundedCourseClient delegate, int limit) {
        this.delegate = Objects.requireNonNull(delegate);
        if (limit < 1 || limit > 32) throw new IllegalArgumentException("Limit must be between 1 and 32");
        permits = new Semaphore(limit);
    }

    public Optional<Course> find(long id, Duration budget) throws IOException, InterruptedException {
        if (Thread.interrupted()) throw new InterruptedException("Lookup interrupted before admission");
        if (!permits.tryAcquire()) throw new BulkheadFullException();
        try {
            return delegate.find(id, budget);
        } finally {
            permits.release();
        }
    }
}
