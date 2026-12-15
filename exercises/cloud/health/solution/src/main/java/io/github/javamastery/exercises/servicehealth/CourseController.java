package io.github.javamastery.exercises.servicehealth;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CourseController {
    private final CourseDisplayProperties properties;

    public CourseController(CourseDisplayProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/api/courses")
    public List<Course> courses() {
        return List.of(new Course(1, properties.title()));
    }

    public record Course(long id, String title) {
    }
}
