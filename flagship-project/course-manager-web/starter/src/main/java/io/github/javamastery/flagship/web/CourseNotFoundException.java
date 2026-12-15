package io.github.javamastery.flagship.web;

final class CourseNotFoundException extends RuntimeException {
    CourseNotFoundException(String message) {
        super(message);
    }
}
