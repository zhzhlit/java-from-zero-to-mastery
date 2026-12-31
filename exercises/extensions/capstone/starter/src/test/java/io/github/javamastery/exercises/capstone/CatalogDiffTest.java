package io.github.javamastery.exercises.capstone;

import java.util.List;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@Disabled("Implement catalog comparison first")
class CatalogDiffTest {
    @Test
    void groupsChangesInCatalogOrderWithoutTreatingReorderingAsAnUpdate() {
        var same = new CatalogImport.Course("keep", "Java", 30);
        var baseline = List.of(same, new CatalogImport.Course("z-old", "Old", 20),
                new CatalogImport.Course("course-a", "SQL", 40), new CatalogImport.Course("a-old", "Old", 10),
                new CatalogImport.Course("course-b", "Git", 25));
        var candidate = List.of(new CatalogImport.Course("z-new", "Spring", 50),
                new CatalogImport.Course("course-b", "Git", 30), new CatalogImport.Course("a-new", "Maven", 15),
                same, new CatalogImport.Course("course-a", "Databases", 40));

        var changes = CatalogDiff.between(baseline, candidate);

        assertEquals(List.of("z-new", "a-new"), changes.added());
        assertEquals(List.of("z-old", "a-old"), changes.removed());
        assertEquals(List.of("course-b", "course-a"), changes.updated());
    }

    @Test
    void reportsNoChangeForDifferentOrderWithIdenticalCourses() {
        var first = new CatalogImport.Course("a", "Java", 30);
        var second = new CatalogImport.Course("b", "SQL", 40);

        assertEquals(new CatalogDiff.Changes(List.of(), List.of(), List.of()),
                CatalogDiff.between(List.of(first, second), List.of(second, first)));
    }
}
