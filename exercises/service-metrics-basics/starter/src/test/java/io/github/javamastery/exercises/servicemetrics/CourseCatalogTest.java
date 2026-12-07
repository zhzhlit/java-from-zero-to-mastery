package io.github.javamastery.exercises.servicemetrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete metrics instrumentation before enabling tests")
class CourseCatalogTest {
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    @AfterEach
    void closeRegistry() {
        registry.close();
    }

    @Test
    void returnsExistingCourse() {
        var catalog = new CourseCatalog(registry);
        assertEquals(new Course(1, "Metrics basics"), catalog.find(1).orElseThrow());
    }

    @Test
    void missingCourseIsEmpty() {
        var catalog = new CourseCatalog(registry);
        assertTrue(catalog.find(99).isEmpty());
        assertTrue(catalog.find(-1).isEmpty());
    }

    @Test
    void countsFoundAndMissingIndependently() {
        var catalog = new CourseCatalog(registry);
        catalog.find(1);
        catalog.find(2);
        catalog.find(99);
        assertEquals(2, registry.get("learning.course.lookup").tag("outcome", "found").timer().count());
        assertEquals(1, registry.get("learning.course.lookup").tag("outcome", "missing").timer().count());
    }

    @Test
    void arbitraryIdsDoNotCreateUnboundedMeters() {
        var catalog = new CourseCatalog(registry);
        for (long id = 100; id < 1100; id++) catalog.find(id);
        assertEquals(2, registry.getMeters().size());
        for (var meter : registry.getMeters()) {
            assertEquals(List.of("outcome"), meter.getId().getTags().stream().map(tag -> tag.getKey()).toList());
        }
        assertEquals(1000, registry.get("learning.course.lookup").tag("outcome", "missing").timer().count());
    }

    @Test
    void concurrentLookupsKeepAccurateCounts() throws Exception {
        var catalog = new CourseCatalog(registry);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = new ArrayList<Future<?>>();
            for (int index = 0; index < 1000; index++) {
                long id = index % 2 == 0 ? 1 : 99;
                futures.add(executor.submit(() -> catalog.find(id)));
            }
            for (var future : futures) future.get();
        }
        assertEquals(500, registry.get("learning.course.lookup").tag("outcome", "found").timer().count());
        assertEquals(500, registry.get("learning.course.lookup").tag("outcome", "missing").timer().count());
    }
}
