package io.github.javamastery.exercises.modularity.api;

import java.util.List;
import java.util.Optional;

public interface CourseCatalog {
    List<Course> all();

    Optional<Course> find(long id);
}
