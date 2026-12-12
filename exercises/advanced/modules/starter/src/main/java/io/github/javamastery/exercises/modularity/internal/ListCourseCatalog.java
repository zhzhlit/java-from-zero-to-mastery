package io.github.javamastery.exercises.modularity.internal;

import io.github.javamastery.exercises.modularity.api.Course;
import io.github.javamastery.exercises.modularity.api.CourseCatalog;

import java.util.List;
import java.util.Optional;

public final class ListCourseCatalog implements CourseCatalog {
    private final List<Course> courses;

    public ListCourseCatalog(List<Course> courses) {
        throw new UnsupportedOperationException("练习：复制课程列表，拒绝 null 和重复 ID");
    }

    @Override
    public List<Course> all() {
        throw new UnsupportedOperationException("练习：返回不可修改且保留输入顺序的课程列表");
    }

    @Override
    public Optional<Course> find(long id) {
        throw new UnsupportedOperationException("练习：校验正数 ID 并查询课程");
    }
}
