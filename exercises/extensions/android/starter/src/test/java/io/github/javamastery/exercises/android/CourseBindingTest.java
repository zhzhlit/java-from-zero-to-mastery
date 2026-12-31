package io.github.javamastery.exercises.android;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.android.CourseScreen.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete CourseScreen binding and CourseLoader first")
class CourseBindingTest {
    private final CourseScreen screen = new CourseScreen();

    @Test
    void queuedResultSurvivesTheGapBetweenViews() {
        var worker = new ArrayDeque<Runnable>();
        var ui = new ArrayDeque<Runnable>();
        var loader = new CourseLoader(screen, () -> List.of("Java"), worker::add, ui::add);
        var oldView = new ArrayList<Phase>();
        var detach = screen.bind(state -> oldView.add(state.phase()));
        loader.refresh();
        worker.remove().run();
        detach.run();
        ui.remove().run();
        assertEquals(List.of(Phase.IDLE, Phase.LOADING), oldView);

        var newView = new ArrayList<State>();
        screen.bind(newView::add);
        assertEquals(List.of(new State(Phase.CONTENT, List.of("Java"))), newView);
        assertTrue(worker.isEmpty());
    }

    @Test
    void replacingTheViewDuringLoadingRoutesFailureToTheNewViewOnly() {
        var first = new ArrayList<Phase>();
        var second = new ArrayList<Phase>();
        var detach = screen.bind(state -> first.add(state.phase()));
        var old = screen.refresh();
        var current = screen.refresh();
        screen.bind(state -> second.add(state.phase()));
        detach.run();
        screen.succeed(old, List.of("stale"));
        screen.fail(current);
        assertEquals(List.of(Phase.IDLE, Phase.LOADING, Phase.LOADING), first);
        assertEquals(List.of(Phase.LOADING, Phase.ERROR), second);
    }

    @Test
    void detachingTwiceCannotRemoveANewerBindingOfTheSameCallback() {
        var phases = new ArrayList<Phase>();
        Consumer<State> render = state -> phases.add(state.phase());
        var first = screen.bind(render);
        var second = screen.bind(render);
        first.run();
        first.run();
        screen.succeed(screen.refresh(), List.of());
        second.run();
        screen.refresh();
        assertEquals(List.of(Phase.IDLE, Phase.IDLE, Phase.LOADING, Phase.EMPTY), phases);
    }

    @Test
    void aRefreshStartedDuringRenderingIsNotClearedByThePreviousResult() {
        var requests = new ArrayList<Request>();
        screen.bind(state -> {
            assertSame(state, screen.state());
            if (state.phase() == Phase.CONTENT) requests.add(screen.refresh());
        });
        screen.succeed(screen.refresh(), List.of("Java"));
        screen.fail(requests.getFirst());
        assertEquals(new State(Phase.ERROR, List.of("Java")), screen.state());
    }

    @Test
    void failedInitialRenderDoesNotLeaveAnUnreachableSubscription() {
        var failure = new IllegalStateException("render failed");
        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> screen.bind(state -> { throw failure; })));
        screen.refresh();
        assertEquals(Phase.LOADING, screen.state().phase());
    }
}
