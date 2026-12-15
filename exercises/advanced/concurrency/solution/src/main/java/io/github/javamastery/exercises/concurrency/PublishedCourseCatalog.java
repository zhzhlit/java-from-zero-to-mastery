package io.github.javamastery.exercises.concurrency;

import java.util.Map;

public class PublishedCourseCatalog {
    private volatile Snapshot current = new Snapshot(0, Map.of());

    public synchronized Snapshot publish(Map<Long, String> courses) {
        Snapshot replacement = new Snapshot(Math.incrementExact(current.version()), courses);
        current = replacement;
        return replacement;
    }

    public Snapshot snapshot() {
        return current;
    }

    public record Snapshot(long version, Map<Long, String> courses) {
        public Snapshot {
            if (version < 0) throw new IllegalArgumentException("版本不能为负数");
            courses = Map.copyOf(courses);
            if (courses.size() > 1000) throw new IllegalArgumentException("课程最多 1000 项");
            courses.forEach((id, title) -> {
                if (id <= 0 || title.isBlank() || title.length() > 200) {
                    throw new IllegalArgumentException("课程 ID 必须为正数，标题为 1 到 200 字符");
                }
            });
        }
    }
}
