package io.github.javamastery.exercises.advanced;

import io.github.javamastery.exercises.concurrency.BatchTaskRunner;
import io.github.javamastery.exercises.concurrency.PublishedCourseCatalog;
import io.github.javamastery.exercises.concurrency.ResourceLimitedTasks;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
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
        throw new UnsupportedOperationException("练习：捕获一次快照，组合资源许可与 JFR，并按输入顺序返回批次结果");
    }
}
