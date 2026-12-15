package io.github.javamastery.flagship.web;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
class CourseService {
    private final CourseRepository repository;

    CourseService(CourseRepository repository) {
        this.repository = repository;
    }

    List<CourseData.Summary> list() {
        throw new UnsupportedOperationException("Implement the course list");
    }

    CourseData.Page page(int page, int size) {
        throw new UnsupportedOperationException("Implement bounded course pagination");
    }

    CourseData.Detail detail(String input) {
        throw new UnsupportedOperationException("Implement the course detail");
    }

    CourseData.Progress progress(String input, String learner) {
        throw new UnsupportedOperationException("Implement the progress summary");
    }

    void setCompletion(String input, String lessonId, boolean completed, String learner) {
        throw new UnsupportedOperationException("Implement the completion update");
    }
}
