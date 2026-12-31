package io.github.javamastery.exercises.architecture;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public final class Enrollment {
    public enum Result { ENROLLED, ALREADY_ENROLLED, FULL, NOT_FOUND, CONFLICT }

    public record Roster(String course, int capacity, Set<String> learners, long version) {
        public Roster {
            learners = Set.copyOf(learners);
            if (course.isBlank() || capacity < 1 || learners.size() > capacity || version < 0
                    || learners.stream().anyMatch(String::isBlank)) {
                throw new IllegalArgumentException("Invalid roster");
            }
        }
    }

    public interface Store {
        Optional<Roster> find(String course);

        // Replace only if the stored revision still precedes next.version() by one.
        boolean replace(Roster next);
    }

    private final Store store;

    public Enrollment(Store store) {
        this.store = store;
    }

    public Result enrollWithRetry(String course, String learner, int maxAttempts) {
        throw new UnsupportedOperationException("Retry only conflicts within the total attempt budget");
    }

    public Result enroll(String course, String learner) {
        throw new UnsupportedOperationException("Validate the request and save a new roster only when a seat is available");
    }
}
