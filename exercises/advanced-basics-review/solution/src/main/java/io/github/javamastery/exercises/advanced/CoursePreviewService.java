package io.github.javamastery.exercises.advanced;

import io.github.javamastery.exercises.concurrency.BatchTaskRunner;
import io.github.javamastery.exercises.concurrency.PublishedCourseCatalog;
import io.github.javamastery.exercises.concurrency.ResourceLimitedTasks;
import io.github.javamastery.exercises.jvm.ObservedTasks;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeoutException;

public class CoursePreviewService {
    @FunctionalInterface
    public interface DetailsLookup {
        String load(long courseId, String publishedTitle) throws Exception;
    }

    private final PublishedCourseCatalog catalog;
    private final ResourceLimitedTasks resources;
    private final DetailsLookup lookup;
    private final BatchTaskRunner runner;

    public CoursePreviewService(PublishedCourseCatalog catalog, ResourceLimitedTasks resources,
                                DetailsLookup lookup, ExecutorService executor) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.resources = Objects.requireNonNull(resources, "resources");
        this.lookup = Objects.requireNonNull(lookup, "lookup");
        runner = new BatchTaskRunner(executor);
    }

    public PreviewBatch preview(List<Long> courseIds, Duration timeout)
            throws InterruptedException, ExecutionException, TimeoutException {
        Objects.requireNonNull(courseIds, "courseIds");
        if (courseIds.size() > 1000) {
            throw new IllegalArgumentException("预览批次最多 1000 项");
        }
        var ids = List.copyOf(courseIds);
        var snapshot = catalog.snapshot();
        for (long id : ids) {
            if (id <= 0 || !snapshot.courses().containsKey(id)) {
                throw new IllegalArgumentException("课程必须存在于本次目录快照");
            }
        }
        List<Callable<PreviewBatch.Preview>> tasks = new ArrayList<>(ids.size());
        for (long id : ids) {
            String title = snapshot.courses().get(id);
            // Permit wait is part of the batch budget, but outside the lookup event duration.
            tasks.add(resources.wrap(() -> ObservedTasks.call(ObservedTasks.Operation.COURSE_LOOKUP,
                    () -> new PreviewBatch.Preview(id, title, lookup.load(id, title)))));
        }
        return new PreviewBatch(snapshot.version(), runner.run(tasks, timeout));
    }
}
