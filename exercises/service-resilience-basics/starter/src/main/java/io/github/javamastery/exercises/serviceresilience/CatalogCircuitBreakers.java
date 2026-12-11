package io.github.javamastery.exercises.serviceresilience;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

public final class CatalogCircuitBreakers {
    public static final Duration OPEN_WAIT = Duration.ofSeconds(5);

    private CatalogCircuitBreakers() {
    }

    public static CircuitBreaker create(String name) {
        return create(name, Clock.systemUTC());
    }

    public static CircuitBreaker create(String name, Clock clock) {
        var config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(2)
                .minimumNumberOfCalls(2)
                .failureRateThreshold(100)
                .permittedNumberOfCallsInHalfOpenState(1)
                .waitDurationInOpenState(OPEN_WAIT)
                .automaticTransitionFromOpenToHalfOpenEnabled(false)
                .ignoreExceptions(BulkheadFullException.class, BudgetExceededException.class,
                        InterruptedException.class, IllegalArgumentException.class)
                .clock(Objects.requireNonNull(clock))
                .build();
        return CircuitBreaker.of(Objects.requireNonNull(name), config);
    }
}
