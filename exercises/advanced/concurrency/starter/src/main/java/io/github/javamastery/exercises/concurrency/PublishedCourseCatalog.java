package io.github.javamastery.exercises.concurrency;

import java.util.Map;

public class PublishedCourseCatalog {
    private volatile Snapshot current = new Snapshot(0, Map.of());

    public synchronized Snapshot publish(Map<Long, String> courses) {
        throw new UnsupportedOperationException("练习：完整构造不可变快照，再发布整个引用并递增版本");
    }

    public Snapshot snapshot() {
        throw new UnsupportedOperationException("练习：读取一次已发布的引用，返回同一版本的快照");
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
