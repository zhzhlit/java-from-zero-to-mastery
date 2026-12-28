package io.github.javamastery.exercises.architecture;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static io.github.javamastery.exercises.architecture.Enrollment.Roster;

public final class MemoryStore implements Enrollment.Store {
    private final Map<String, Roster> courses = new HashMap<>();

    public MemoryStore(Roster... initial) {
        for (var roster : initial) {
            if (courses.putIfAbsent(roster.course(), roster) != null) {
                throw new IllegalArgumentException("Duplicate course");
            }
        }
    }

    @Override
    public synchronized Optional<Roster> find(String course) {
        return Optional.ofNullable(courses.get(course));
    }

    @Override
    public synchronized boolean replace(Roster next) {
        var current = courses.get(next.course());
        if (current == null || current.version() != next.version() - 1) return false;
        courses.put(next.course(), next);
        return true;
    }
}
