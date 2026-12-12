package io.github.javamastery.flagship.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses")
class CourseController {
    private final CourseService courses;

    CourseController(CourseService courses) {
        this.courses = courses;
    }

    @GetMapping
    List<CourseData.Summary> list() {
        return courses.list();
    }

    @GetMapping("/{code}")
    CourseData.Detail detail(@PathVariable("code") String code) {
        return courses.detail(code);
    }

    @GetMapping("/{code}/progress")
    CourseData.Progress progress(@PathVariable("code") String code) {
        return courses.progress(code);
    }

    @PutMapping("/{code}/lessons/{lessonId}/progress")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void completion(@PathVariable("code") String code, @PathVariable("lessonId") String lessonId,
                    @Valid @RequestBody Completion body) {
        courses.setCompletion(code, lessonId, body.completed());
    }

    record Completion(@NotNull Boolean completed) {}
}
