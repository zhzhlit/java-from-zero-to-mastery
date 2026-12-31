package io.github.javamastery.exercises.capstone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

final class CatalogDiff {
    record Changes(List<String> added, List<String> removed, List<String> updated) {
        Changes {
            added = List.copyOf(added);
            removed = List.copyOf(removed);
            updated = List.copyOf(updated);
        }
    }

    private CatalogDiff() {}

    // Both previews have already been validated for unique IDs.
    static Changes between(List<CatalogImport.Course> baseline, List<CatalogImport.Course> candidate) {
        var remaining = new HashMap<String, CatalogImport.Course>();
        for (var course : baseline) {
            remaining.put(course.id(), course);
        }

        var added = new ArrayList<String>();
        var updated = new ArrayList<String>();
        for (var course : candidate) {
            var old = remaining.remove(course.id());
            if (old == null) {
                added.add(course.id());
            } else if (!old.equals(course)) {
                updated.add(course.id());
            }
        }

        // Report removals in baseline order, independent of map iteration order.
        var removed = baseline.stream().map(CatalogImport.Course::id).filter(remaining::containsKey).toList();
        return new Changes(added, removed, updated);
    }
}
