package io.github.javamastery.exercises.servicehealth;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CourseController {
    @GetMapping("/api/courses")
    public List<Course> courses() {
        return List.of(new Course(1, "服务健康检查"));
    }

    public record Course(long id, String title) {
    }
}
