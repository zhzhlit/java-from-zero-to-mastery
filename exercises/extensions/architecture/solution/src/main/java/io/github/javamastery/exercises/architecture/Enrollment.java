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
        if (maxAttempts < 1) throw new IllegalArgumentException("At least one attempt is required");
        // Each conflict invalidates the snapshot. Re-run the whole use case, not just replace.
        for (int remaining = maxAttempts; ; remaining--) {
            var result = enroll(course, learner);
            if (result != Result.CONFLICT || remaining == 1) return result;
        }
    }

    public Result enroll(String course, String learner) {
        if (course == null || course.isBlank() || learner == null || learner.isBlank()) {
            throw new IllegalArgumentException("Course and learner are required");
        }
        var current = store.find(course).orElse(null);
        if (current == null) return Result.NOT_FOUND;
        if (current.learners().contains(learner)) return Result.ALREADY_ENROLLED;
        if (current.learners().size() == current.capacity()) return Result.FULL;

        var learners = new HashSet<>(current.learners());
        learners.add(learner);
        var next = new Roster(course, current.capacity(), learners, Math.incrementExact(current.version()));
        return store.replace(next) ? Result.ENROLLED : Result.CONFLICT;
    }
}
