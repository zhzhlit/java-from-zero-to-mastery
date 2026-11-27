package io.github.javamastery.exercises.jvm;

import jdk.jfr.Recording;

import java.nio.file.Files;
import java.time.Duration;
import java.util.List;

public class TaskObservationDemo {
    public static void main(String[] args) throws Exception {
        if (args.length != 0) {
            throw new IllegalArgumentException("Usage: TaskObservationDemo (no arguments)");
        }
        var path = Files.createTempDirectory("java-mastery-jfr-").resolve("course-operations.jfr");
        try (var recording = new Recording()) {
            recording.enable(CourseOperationEvent.class).withThreshold(Duration.ZERO).withoutStackTrace();
            recording.setMaxSize(2 * 1024 * 1024L);
            recording.start();
            ObservedTasks.call(ObservedTasks.Operation.COURSE_LOOKUP, () -> "Java");
            ObservedTasks.call(ObservedTasks.Operation.CATALOG_REFRESH, () -> List.of("Java", "JVM").size());
            recording.stop();
            recording.dump(path);
        }
        var summary = TaskObservationSummary.read(path);
        System.out.println("Recording: " + path);
        System.out.println("Observed tasks: " + summary.count());
        System.out.println("Failed tasks: " + summary.failures());
        System.out.println("Total observed duration: " + summary.totalDuration());
        System.out.println("Longest observed duration: " + summary.longestDuration());
    }
}
