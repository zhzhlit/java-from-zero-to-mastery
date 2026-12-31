package io.github.javamastery.exercises.architecture;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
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
    @org.junit.jupiter.api.Disabled("Complete afterBothReads first")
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

    @Test
    @org.junit.jupiter.api.Disabled("Complete raceWithRetry and release retries without waiting")
    default void retryReportsFullForTheOtherLearner() throws Exception {
        var results = raceWithRetry("alice", "bob");
        assertTrue(results.containsAll(List.of(Result.ENROLLED, Result.FULL)), results::toString);
        String winner = results.getFirst() == Result.ENROLLED ? "alice" : "bob";
        assertEquals(new Roster("A", 1, Set.of(winner), 1), store().find("A").orElseThrow());
    }

    @Test
    @org.junit.jupiter.api.Disabled("Complete raceWithRetry and release retries without waiting")
    default void retryRecognizesTheSameLearner() throws Exception {
        var results = raceWithRetry("alice", "alice");
        assertTrue(results.containsAll(List.of(Result.ENROLLED, Result.ALREADY_ENROLLED)), results::toString);
        assertEquals(new Roster("A", 1, Set.of("alice"), 1), store().find("A").orElseThrow());
    }

    @Test
    @org.junit.jupiter.api.Disabled("Complete raceWithRetry and release retries without waiting")
    default void retryPreservesBothLearnersWithTwoSeats() throws Exception {
        assertTrue(store().replace(new Roster("A", 2, Set.of(), 1)));
        assertEquals(List.of(Result.ENROLLED, Result.ENROLLED), raceWithRetry("alice", "bob"));
        assertEquals(new Roster("A", 2, Set.of("alice", "bob"), 3), store().find("A").orElseThrow());
    }

    private List<Result> raceWithRetry(String first, String second) throws Exception {
        throw new UnsupportedOperationException("Race two requests with two attempts each, returning results in submission order");
    }

    private static Store afterBothReads(Store delegate) {
        throw new UnsupportedOperationException("Wait for both snapshots before allowing either write");
    }
}
