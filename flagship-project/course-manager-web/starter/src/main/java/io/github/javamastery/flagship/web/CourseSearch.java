package io.github.javamastery.flagship.web;

import java.io.IOException;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.stereotype.Component;

@Component
@DependsOnDatabaseInitialization
class CourseSearch implements AutoCloseable {
    enum Order { ASC, DESC }

    private final CourseRepository courses;

    CourseSearch(CourseRepository courses) {
        this.courses = courses;
    }

    CourseData.Page page(String keyword, Order order, int page, int size) throws IOException {
        throw new UnsupportedOperationException("Use index sorting and keep exact totals separate from page collection");
    }

    @Override
    public void close() throws IOException {
        // Release the reader, directory and analyzer once the exercise creates them.
    }
}
