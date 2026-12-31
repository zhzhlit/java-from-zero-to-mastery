package io.github.javamastery.exercises.android;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.android.CourseScreen.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete CourseScreen and CourseLoader first")
class CourseLoaderTest {
    private final CourseScreen screen = new CourseScreen();
    private final ArrayDeque<Runnable> worker = new ArrayDeque<>();
    private final ArrayDeque<Runnable> ui = new ArrayDeque<>();

    @Test
    void readsOnlyOnWorkerAndDeliversAnImmutableSnapshotOnUi() {
        var titles = new ArrayList<String>();
        var loader = new CourseLoader(screen, () -> titles, worker::add, ui::add);
        loader.refresh();
        assertEquals(Phase.LOADING, screen.state().phase());
        assertTrue(ui.isEmpty());
        titles.add("Java");
        worker.remove().run();
        titles.clear();
        assertEquals(Phase.LOADING, screen.state().phase());
        ui.remove().run();
        assertEquals(new State(Phase.CONTENT, List.of("Java")), screen.state());
    }

    @Test
    void failureKeepsContentAndWaitsForTheUiQueue() {
        screen.succeed(screen.refresh(), List.of("SQL"));
        new CourseLoader(screen, () -> { throw new IOException("offline"); }, worker::add, ui::add).refresh();
        worker.remove().run();
        assertEquals(Phase.LOADING, screen.state().phase());
        ui.remove().run();
        assertEquals(new State(Phase.ERROR, List.of("SQL")), screen.state());
    }

    @Test
    void lateSuccessCannotReplaceTheNewerResult() {
        var responses = new ArrayDeque<>(List.of("new", "old"));
        var loader = new CourseLoader(screen, () -> List.of(responses.remove()), worker::add, ui::add);
        loader.refresh();
        loader.refresh();
        // Finish the second task first while keeping UI delivery in FIFO order.
        worker.removeLast().run();
        worker.removeFirst().run();
        ui.remove().run();
        assertEquals(new State(Phase.CONTENT, List.of("new")), screen.state());
        ui.remove().run();
        assertEquals(new State(Phase.CONTENT, List.of("new")), screen.state());
    }

    @Test
    void rejectedSubmissionEndsLoadingImmediately() {
        var loader = new CourseLoader(screen, List::of,
                task -> { throw new RejectedExecutionException(); }, ui::add);
        loader.refresh();
        assertEquals(Phase.ERROR, screen.state().phase());
        assertTrue(ui.isEmpty());
    }

    @Test
    void programmingErrorsAreNotReportedAsNetworkFailures() {
        var error = new IllegalStateException("invalid configuration");
        new CourseLoader(screen, () -> { throw error; }, worker::add, ui::add).refresh();
        assertSame(error, assertThrows(IllegalStateException.class, worker.remove()::run));
        assertTrue(ui.isEmpty());
    }
}
