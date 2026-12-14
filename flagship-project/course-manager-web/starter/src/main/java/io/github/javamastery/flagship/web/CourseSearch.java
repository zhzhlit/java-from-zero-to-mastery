package io.github.javamastery.flagship.web;

import java.io.IOException;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.stereotype.Component;

@Component
@DependsOnDatabaseInitialization
class CourseSearch {
    enum Order { ASC, DESC }

    private final CourseRepository courses;

    CourseSearch(CourseRepository courses) {
        this.courses = courses;
    }

    CourseData.Page page(String keyword, Order order, int page, int size) throws IOException {
        throw new UnsupportedOperationException("Index courses and return sorted keyword matches");
    }
}
