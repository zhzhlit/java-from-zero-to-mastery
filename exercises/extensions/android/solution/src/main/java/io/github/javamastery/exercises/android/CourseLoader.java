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

    // Called on the UI thread. The owner supplies and manages both executors.
    public void refresh() {
        var request = screen.refresh();
        try {
            worker.execute(() -> load(request));
        } catch (RejectedExecutionException rejected) {
            // The worker never accepted the task; we are still on the UI thread.
            screen.fail(request);
        }
    }

    private void load(CourseScreen.Request request) {
        List<String> titles;
        try {
            // Snapshot before posting: the source may reuse its list after this task ends.
            titles = List.copyOf(source.load());
        } catch (IOException failure) {
            ui.execute(() -> screen.fail(request));
            return;
        }
        ui.execute(() -> screen.succeed(request, titles));
    }
}
