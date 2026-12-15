package io.github.javamastery.exercises.modularity;

import io.github.javamastery.exercises.modularity.api.Course;

import java.util.List;

public class ModularityDemo {
    public static void main(String[] args) {
        var catalog = Catalogs.inMemory(List.of(new Course(1, "Java 模块化"), new Course(2, "依赖边界")));
        System.out.println("Named module: " + ModularityDemo.class.getModule().isNamed());
        System.out.println("Courses: " + catalog.all().size());
        System.out.println("Course 1: " + catalog.find(1).orElseThrow().title());
    }
}
