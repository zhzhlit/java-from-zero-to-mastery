package io.github.javamastery.exercises.modularity.internal;

import io.github.javamastery.exercises.modularity.api.Course;
import io.github.javamastery.exercises.modularity.api.CourseCatalog;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

public final class ListCourseCatalog implements CourseCatalog {
    private final List<Course> courses;

    public ListCourseCatalog(List<Course> courses) {
        this.courses = List.copyOf(courses);
        var ids = new HashSet<Long>();
        for (Course course : this.courses) {
            if (!ids.add(course.id())) {
                throw new IllegalArgumentException("课程 ID 不能重复");
            }
        }
    }

    @Override
    public List<Course> all() {
        return courses;
    }

    @Override
    public Optional<Course> find(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("课程 ID 必须为正数");
        }
        return courses.stream().filter(course -> course.id() == id).findFirst();
    }
}
