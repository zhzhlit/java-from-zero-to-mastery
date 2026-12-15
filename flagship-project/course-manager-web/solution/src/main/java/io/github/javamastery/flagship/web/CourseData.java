package io.github.javamastery.flagship.web;

import java.util.List;

final class CourseData {
    private CourseData() {}

    record Summary(String code, String title, String level) {}
    record Page(List<Summary> items, int page, int size, long total) {}
    record Lesson(String id, String title, int durationMinutes) {}
    record Detail(String code, String title, String level, List<Lesson> lessons) {}
    record Progress(String courseCode, int totalLessons, List<String> completedLessonIds,
                    int completionPercent) {}
}
