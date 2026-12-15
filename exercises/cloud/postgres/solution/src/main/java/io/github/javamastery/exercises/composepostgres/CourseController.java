package io.github.javamastery.exercises.composepostgres;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CourseController {
    private final CourseRepository repository;

    public CourseController(CourseRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/courses")
    public List<Course> courses() {
        return repository.findAll();
    }
}
