package io.github.javamastery.exercises.modularity;

import io.github.javamastery.exercises.modularity.api.Course;
import io.github.javamastery.exercises.modularity.api.CourseCatalog;
import io.github.javamastery.exercises.modularity.internal.ListCourseCatalog;

import java.util.List;

public final class Catalogs {
    private Catalogs() {
    }

    public static CourseCatalog inMemory(List<Course> courses) {
        return new ListCourseCatalog(courses);
    }
}
