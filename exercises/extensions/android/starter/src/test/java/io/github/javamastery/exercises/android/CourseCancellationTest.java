package io.github.javamastery.exercises.android;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.android.CourseScreen.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete cancellation in CourseLoader and CourseScreen first")
class CourseCancellationTest {
    private final CourseScreen screen = new CourseScreen();
    private final ArrayDeque<Runnable> worker = new ArrayDeque<>();
    private final ArrayDeque<Runnable> ui = new ArrayDeque<>();
    private final CourseLoader loader = new CourseLoader(screen, () -> List.of("new"), worker::add, ui::add);

    @Test
    void cancellingBeforeExecutionSkipsTheReadAndNotifiesOnlyOnce() {
        var phases = new ArrayList<Phase>();
        screen.bind(state -> phases.add(state.phase()));
        var queued = new CourseLoader(screen, () -> fail("unexpected read"), worker::add, ui::add);
        var cancel = queued.refreshCancellable();
        cancel.run();
        cancel.run();
        worker.remove().run();
        assertTrue(ui.isEmpty());
        assertEquals(List.of(Phase.IDLE, Phase.LOADING, Phase.IDLE), phases);
    }

    @Test
    void queuedSuccessCannotOverwriteRestoredContent() {
        screen.succeed(screen.refresh(), List.of("old"));
        var cancel = loader.refreshCancellable();
        worker.remove().run();
        cancel.run();
        ui.remove().run();
        assertEquals(new State(Phase.CONTENT, List.of("old")), screen.state());
    }

    @Test
    void queuedFailureCannotTurnAnEmptyResultIntoAnError() {
        screen.succeed(screen.refresh(), List.of());
        var offline = new CourseLoader(screen, () -> { throw new IOException("offline"); }, worker::add, ui::add);
        var cancel = offline.refreshCancellable();
        worker.remove().run();
        cancel.run();
        ui.remove().run();
        assertEquals(Phase.EMPTY, screen.state().phase());
    }

    @Test
    void cancellingTheNewestOfTwoRequestsRestoresTheLastStableState() {
        screen.succeed(screen.refresh(), List.of("old"));
        screen.fail(screen.refresh());
        var first = loader.refreshCancellable();
        var second = loader.refreshCancellable();
        first.run();
        assertEquals(Phase.LOADING, screen.state().phase());
        second.run();
        assertEquals(new State(Phase.ERROR, List.of("old")), screen.state());
    }

    @Test
    void completedRequestCannotBeCancelledRetroactively() {
        var cancel = loader.refreshCancellable();
        worker.remove().run();
        ui.remove().run();
        cancel.run();
        assertEquals(new State(Phase.CONTENT, List.of("new")), screen.state());
    }
}
