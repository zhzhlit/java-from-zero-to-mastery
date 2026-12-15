package io.github.javamastery.exercises.modularity.api;

import java.util.Objects;

public record Course(long id, String title) {
    public Course {
        if (id <= 0 || Objects.requireNonNull(title, "title").isBlank() || title.length() > 200) {
            throw new IllegalArgumentException("课程 ID 必须为正数，标题非空白且长度为 1 到 200");
        }
    }
}
