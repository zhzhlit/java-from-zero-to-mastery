package io.github.javamastery.flagship.web;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
class CourseService {
    private final CourseRepository repository;

    CourseService(CourseRepository repository) {
        this.repository = repository;
    }

    List<CourseData.Summary> list() {
        return repository.list();
    }

    CourseData.Page page(int page, int size) {
        long offset = (page - 1L) * size;
        long total = repository.count();
        var items = offset >= total ? List.<CourseData.Summary>of() : repository.page(offset, size);
        return new CourseData.Page(items, page, size, total);
    }

    CourseData.Detail detail(String input) {
        String code = input.strip().toUpperCase(Locale.ROOT);
        var course = repository.find(code).orElseThrow(() -> new CourseNotFoundException("Course not found"));
        return new CourseData.Detail(code, course.title(), course.level(), repository.lessons(code));
    }

    CourseData.Progress progress(String input, String learner) {
        var course = detail(input);
        var completed = repository.completedLessonIds(course.code(), learner);
        int total = course.lessons().size();
        int percent = total == 0 ? 0 : completed.size() * 100 / total;
        return new CourseData.Progress(course.code(), total, completed, percent);
    }

    void setCompletion(String input, String lessonId, boolean completed, String learner) {
        var course = detail(input);
        String id = lessonId.strip().toLowerCase(Locale.ROOT);
        if (course.lessons().stream().noneMatch(lesson -> lesson.id().equals(id))) {
            throw new CourseNotFoundException("Lesson not found in this course");
        }
        repository.setCompletion(course.code(), id, completed, learner);
    }
}
