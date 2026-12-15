package io.github.javamastery.exercises.advanced;

import io.github.javamastery.exercises.concurrency.PublishedCourseCatalog;
import io.github.javamastery.exercises.concurrency.ResourceLimitedTasks;
import io.github.javamastery.exercises.jvm.CourseOperationEvent;
import io.github.javamastery.exercises.jvm.JvmMemoryDiagnostics;
import io.github.javamastery.exercises.jvm.TaskObservationSummary;
import jdk.jfr.Recording;

import java.nio.file.Files;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

public class AdvancedReviewDemo {
    public static void main(String[] args) throws Exception {
        if (args.length != 0) {
            throw new IllegalArgumentException("Usage: AdvancedReviewDemo (no arguments)");
        }
        var catalog = new PublishedCourseCatalog();
        catalog.publish(Map.of(1L, "Java 高级", 2L, "JVM 观察"));
        var path = Files.createTempDirectory("java-advanced-review-").resolve("preview.jfr");
        boolean terminated;
        try (var recording = new Recording()) {
            recording.enable(CourseOperationEvent.class).withThreshold(Duration.ZERO).withoutStackTrace();
            recording.setMaxSize(2 * 1024 * 1024L);
            recording.start();
            var executor = Executors.newVirtualThreadPerTaskExecutor();
            try (executor) {
                var service = new CoursePreviewService(catalog, new ResourceLimitedTasks(2),
                        (id, title) -> "Preview: " + title, executor);
                var batch = service.preview(List.of(2L, 1L), Duration.ofSeconds(3));
                System.out.println("Catalog version: " + batch.catalogVersion());
                System.out.println("Titles in request order: " + batch.previews().stream().map(PreviewBatch.Preview::title).toList());
            }
            terminated = executor.isTerminated();
            recording.stop();
            recording.dump(path);
        }
        var summary = TaskObservationSummary.read(path);
        System.out.println("Observed lookups: " + summary.count());
        System.out.println("Failed lookups: " + summary.failures());
        System.out.println("Executor terminated: " + terminated);
        System.out.println("JVM PID: " + JvmMemoryDiagnostics.capture().pid());
        System.out.println("Recording: " + path);
    }
}
