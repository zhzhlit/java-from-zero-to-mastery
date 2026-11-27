package io.github.javamastery.exercises.advanced;

import java.util.List;
import java.util.Objects;

public record PreviewBatch(long catalogVersion, List<Preview> previews) {
    public PreviewBatch {
        if (catalogVersion < 0) {
            throw new IllegalArgumentException("目录版本不能为负数");
        }
        previews = List.copyOf(previews);
    }

    public record Preview(long courseId, String title, String details) {
        public Preview {
            if (courseId <= 0 || Objects.requireNonNull(title, "title").isBlank()) {
                throw new IllegalArgumentException("课程 ID 必须为正数，标题不能为空白");
            }
            Objects.requireNonNull(details, "details");
        }
    }
}
