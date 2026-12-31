package io.github.javamastery.exercises.android;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

public final class CourseLoader {
    @FunctionalInterface
    public interface Source {
        List<String> load() throws IOException;
    }

    private final CourseScreen screen;
    private final Source source;
    private final Executor worker;
    private final Executor ui;

    public CourseLoader(CourseScreen screen, Source source, Executor worker, Executor ui) {
        this.screen = screen;
        this.source = source;
        this.worker = worker;
        this.ui = ui;
    }

    public Runnable refreshCancellable() {
        throw new UnsupportedOperationException("Return a UI cancellation action and skip queued reads after cancellation");
    }

    // Called on the UI thread. The owner supplies and manages both executors.
    public void refresh() {
        throw new UnsupportedOperationException("Load off the UI thread and deliver a snapshot or failure");
    }
}
