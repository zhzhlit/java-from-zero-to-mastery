package io.github.javamastery.exercises.architecture;

import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.architecture.Enrollment.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete Enrollment.enrollWithRetry first")
class EnrollmentRetryTest {
    @Test
    void rebuildsTheRosterWithoutLosingTheOtherLearner() {
        var store = new RacingStore(2, "bob");
        assertEquals(Result.ENROLLED, new Enrollment(store).enrollWithRetry("A", "alice", 2));
        assertEquals(new Roster("A", 2, Set.of("alice", "bob"), 2), store.current);
        assertEquals(2, store.reads);
        assertEquals(2, store.writes);
    }

    @Test
    void rechecksFullAndDuplicateBeforeAnotherWrite() {
        var full = new RacingStore(1, "bob");
        assertEquals(Result.FULL, new Enrollment(full).enrollWithRetry("A", "alice", 3));
        assertEquals(1, full.writes);
        var duplicate = new RacingStore(1, "alice");
        assertEquals(Result.ALREADY_ENROLLED, new Enrollment(duplicate).enrollWithRetry("A", "alice", 3));
        assertEquals(1, duplicate.writes);
    }

    @Test
    void countsTheInitialAttemptAndRejectsInvalidBudgetsBeforeReading() {
        var store = new RacingStore(2, "bob");
        var enrollment = new Enrollment(store);
        assertThrows(IllegalArgumentException.class, () -> enrollment.enrollWithRetry("A", "alice", 0));
        assertEquals(0, store.reads);
        assertEquals(Result.CONFLICT, enrollment.enrollWithRetry("A", "alice", 1));
        assertEquals(1, store.reads);
        assertEquals(1, store.writes);
    }

    @Test
    void propagatesStorageFailuresWithoutRetry() {
        var failure = new IllegalStateException("Commit outcome unknown");
        var store = new RacingStore(2, "bob") {
            @Override
            public boolean replace(Roster next) {
                throw failure;
            }
        };
        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> new Enrollment(store).enrollWithRetry("A", "alice", 3)));
        assertEquals(1, store.reads);
    }

    private static class RacingStore implements Store {
        private final String competitor;
        private Roster current;
        int reads;
        int writes;

        RacingStore(int capacity, String competitor) {
            current = new Roster("A", capacity, Set.of(), 0);
            this.competitor = competitor;
        }

        @Override
        public Optional<Roster> find(String course) {
            reads++;
            return Optional.of(current);
        }

        @Override
        public boolean replace(Roster next) {
            // Simulate a competing commit immediately before the first conditional write.
            if (++writes == 1) {
                current = new Roster("A", current.capacity(), Set.of(competitor), 1);
            }
            if (next.version() != current.version() + 1) return false;
            current = next;
            return true;
        }
    }
}
