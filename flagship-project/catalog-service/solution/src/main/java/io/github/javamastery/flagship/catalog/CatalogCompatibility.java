package io.github.javamastery.flagship.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class CatalogCompatibility {
    private CatalogCompatibility() {}

    static List<String> removals(List<CatalogController.Detail> baseline, Map<String, Set<String>> candidate) {
        var problems = new ArrayList<String>();
        for (var course : baseline) {
            var lessonIds = candidate.get(course.code());
            if (lessonIds == null) {
                problems.add("Removed course: " + course.code());
                continue;
            }
            for (var lesson : course.lessons()) {
                if (!lessonIds.contains(lesson.id())) {
                    problems.add("Removed lesson: " + course.code() + "/" + lesson.id());
                }
            }
        }
        return List.copyOf(problems);
    }
}
