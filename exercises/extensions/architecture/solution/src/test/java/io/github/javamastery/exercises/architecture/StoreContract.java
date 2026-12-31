package io.github.javamastery.exercises.architecture;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.architecture.Enrollment.*;
import static org.junit.jupiter.api.Assertions.*;

interface StoreContract {
    Store store();

    @Test
    default void rejectsMissingAndSkippedRevisionsWithoutMutation() {
        var store = store();
        assertFalse(store.replace(new Roster("missing", 1, Set.of("alice"), 1)));
        assertTrue(store.find("missing").isEmpty());
        assertFalse(store.replace(new Roster("B", 2, Set.of("alice"), 9)));
        assertEquals(new Roster("B", 2, Set.of("bob"), 7), store.find("B").orElseThrow());
    }

    @Test
    default void onlyOneWriterClaimsTheLastSeat() throws Exception {
        var store = store();
        var race = new Enrollment(afterBothReads(store));
        try (var pool = Executors.newFixedThreadPool(2)) {
            var alice = pool.submit(() -> race.enroll("A", "alice"));
            var bob = pool.submit(() -> race.enroll("A", "bob"));
            var results = List.of(alice.get(10, TimeUnit.SECONDS), bob.get(10, TimeUnit.SECONDS));
            assertTrue(results.containsAll(List.of(Result.ENROLLED, Result.CONFLICT)), results::toString);
            String winner = results.getFirst() == Result.ENROLLED ? "alice" : "bob";
            assertEquals(new Roster("A", 1, Set.of(winner), 1), store.find("A").orElseThrow());
            var retry = new Enrollment(store);
            assertEquals(Result.ALREADY_ENROLLED, retry.enroll("A", winner));
            assertEquals(Result.FULL, retry.enroll("A", winner.equals("alice") ? "bob" : "alice"));
        }
    }

    private static Store afterBothReads(Store delegate) {
        var barrier = new CyclicBarrier(2);
        return new Store() {
            @Override
            public Optional<Roster> find(String course) {
                // Wait outside the adapter so neither reader holds its lock or connection.
                var snapshot = delegate.find(course);
                try {
                    barrier.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(interrupted);
                } catch (BrokenBarrierException | TimeoutException failure) {
                    throw new AssertionError(failure);
                }
                return snapshot;
            }

            @Override
            public boolean replace(Roster next) {
                return delegate.replace(next);
            }
        };
    }
}
