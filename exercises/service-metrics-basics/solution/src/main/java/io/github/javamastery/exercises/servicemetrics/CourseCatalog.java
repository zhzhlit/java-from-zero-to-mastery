package io.github.javamastery.exercises.servicemetrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class CourseCatalog {
    private final Map<Long, Course> courses = Map.of(
            1L, new Course(1, "Metrics basics"),
            2L, new Course(2, "Low-cardinality tags"));
    private final MeterRegistry registry;
    private final Timer found;
    private final Timer missing;

    public CourseCatalog(MeterRegistry registry) {
        this.registry = registry;
        this.found = Timer.builder("learning.course.lookup").description("Course lookup duration")
                .tag("outcome", "found").register(registry);
        this.missing = Timer.builder("learning.course.lookup").description("Course lookup duration")
                .tag("outcome", "missing").register(registry);
    }

    public Optional<Course> find(long id) {
        var sample = Timer.start(registry);
        Course course = courses.get(id);
        sample.stop(course == null ? missing : found);
        return Optional.ofNullable(course);
    }
}
