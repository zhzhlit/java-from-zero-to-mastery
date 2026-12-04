package io.github.javamastery.exercises.servicehealth;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("learning")
public record CourseDisplayProperties(String title) {
    public CourseDisplayProperties {
        if (title == null || title.isBlank() || title.length() > 200) {
            throw new IllegalArgumentException("learning.title must be non-blank and at most 200 characters");
        }
    }
}
