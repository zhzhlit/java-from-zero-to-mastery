package io.github.javamastery.exercises.android;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.android.CourseScreen.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete CourseScreen first")
class CourseScreenTest {
    private final CourseScreen screen = new CourseScreen();

    @Test
    void separatesInitialLoadingFailureAndSuccessfulEmptyResult() {
        assertEquals(new State(Phase.IDLE, List.of()), screen.state());
        var request = screen.refresh();
        assertEquals(new State(Phase.LOADING, List.of()), screen.state());
        screen.fail(request);
        assertEquals(new State(Phase.ERROR, List.of()), screen.state());
        screen.succeed(screen.refresh(), List.of());
        assertEquals(new State(Phase.EMPTY, List.of()), screen.state());
    }

    @Test
    void retainsContentUntilTheNextSuccess() {
        screen.succeed(screen.refresh(), List.of("Java"));
        var request = screen.refresh();
        assertEquals(new State(Phase.LOADING, List.of("Java")), screen.state());
        screen.fail(request);
        assertEquals(new State(Phase.ERROR, List.of("Java")), screen.state());
        screen.succeed(screen.refresh(), List.of());
        assertEquals(new State(Phase.EMPTY, List.of()), screen.state());
    }

    @Test
    void ignoresSupersededForeignAndRepeatedCallbacks() {
        var old = screen.refresh();
        var current = screen.refresh();
        screen.succeed(old, List.of("old"));
        screen.fail(new CourseScreen().refresh());
        assertEquals(Phase.LOADING, screen.state().phase());
        screen.succeed(current, List.of("Java"));
        screen.fail(old);
        screen.fail(current);
        screen.succeed(current, List.of("duplicate"));
        assertEquals(new State(Phase.CONTENT, List.of("Java")), screen.state());
    }

    @Test
    void failureAlsoConsumesTheRequest() {
        var request = screen.refresh();
        screen.fail(request);
        screen.succeed(request, List.of("late"));
        assertEquals(Phase.ERROR, screen.state().phase());
    }

    @Test
    void publishesImmutableSnapshots() {
        var titles = new ArrayList<>(List.of("Java", "SQL"));
        screen.succeed(screen.refresh(), titles);
        var snapshot = screen.state();
        titles.clear();
        screen.succeed(screen.refresh(), List.of("JVM"));
        assertEquals(List.of("Java", "SQL"), snapshot.titles());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.titles().clear());
    }
}
