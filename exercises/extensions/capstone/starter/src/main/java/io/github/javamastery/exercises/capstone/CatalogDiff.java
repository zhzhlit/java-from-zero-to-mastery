package io.github.javamastery.exercises.capstone;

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
        throw new UnsupportedOperationException("Compare two normalized course lists by ID");
    }
}
