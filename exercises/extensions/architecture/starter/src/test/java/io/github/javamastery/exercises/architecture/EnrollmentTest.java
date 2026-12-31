package io.github.javamastery.exercises.architecture;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.architecture.Enrollment.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete Enrollment and MemoryStore first")
class EnrollmentTest implements StoreContract {
    @Override
    public Store store() {
        return store;
    }

    private final MemoryStore store = new MemoryStore(new Roster("A", 1, Set.of(), 0),
            new Roster("B", 2, Set.of("bob"), 7));
    private final Enrollment enrollment = new Enrollment(store);

    @Test
    void distinguishesDuplicateFromFullAndOnlyWritesOnSuccess() {
        assertEquals(Result.ENROLLED, enrollment.enroll("A", "alice"));
        assertEquals(Result.ALREADY_ENROLLED, enrollment.enroll("A", "alice"));
        assertEquals(Result.FULL, enrollment.enroll("A", "bob"));
        assertEquals(Result.NOT_FOUND, enrollment.enroll("missing", "alice"));
        assertEquals(new Roster("A", 1, Set.of("alice"), 1), store.find("A").orElseThrow());
        assertEquals(Result.ENROLLED, enrollment.enroll("B", "alice"));
        assertEquals(new Roster("B", 2, Set.of("alice", "bob"), 8), store.find("B").orElseThrow());
    }

    @Test
    void staleSnapshotCannotOverwriteTheLastSeat() {
        Store racing = new Store() {
            public java.util.Optional<Roster> find(String course) {
                var snapshot = store.find(course);
                assertEquals(Result.ENROLLED, enrollment.enroll(course, "bob"));
                return snapshot;
            }

            public boolean replace(Roster next) {
                return store.replace(next);
            }
        };
        assertEquals(Result.CONFLICT, new Enrollment(racing).enroll("A", "alice"));
        assertEquals(Result.FULL, enrollment.enroll("A", "alice"));
        assertEquals(Set.of("bob"), store.find("A").orElseThrow().learners());
    }

    @Test
    void rejectsInvalidInputAndProtectsSnapshots() {
        var names = new HashSet<>(Set.of("alice"));
        var snapshot = new Roster("A", 2, names, 0);
        names.clear();
        assertEquals(Set.of("alice"), snapshot.learners());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.learners().clear());
        assertThrows(IllegalArgumentException.class, () -> enrollment.enroll("A", " "));
        assertThrows(IllegalArgumentException.class, () -> new Roster("A", 1, Set.of("a", "b"), 0));
        assertFalse(store.replace(new Roster("A", 1, Set.of("bob"), 2)));
    }
}
