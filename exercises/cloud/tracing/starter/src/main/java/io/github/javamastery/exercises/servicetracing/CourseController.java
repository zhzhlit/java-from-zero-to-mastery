package io.github.javamastery.exercises.servicetracing;

import io.micrometer.tracing.Tracer;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CourseController {
    private final CatalogClient catalog;
    private final Tracer tracer;

    public CourseController(CatalogClient catalog, Tracer tracer) {
        this.catalog = catalog;
        this.tracer = tracer;
    }

    @GetMapping("/api/learning/{id}")
    public ResponseEntity<Course> learning(@PathVariable("id") long id) {
        return response(catalog.find(id));
    }

    @GetMapping("/api/catalog/{id}")
    public ResponseEntity<Course> catalog(@PathVariable("id") long id) {
        if (id != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found");
        return response(new Course(1, "Trace context basics"));
    }

    private ResponseEntity<Course> response(Course course) {
        var response = ResponseEntity.ok();
        var span = tracer.currentSpan();
        if (span != null) response.header("X-Trace-Id", span.context().traceId());
        return response.body(course);
    }
}
