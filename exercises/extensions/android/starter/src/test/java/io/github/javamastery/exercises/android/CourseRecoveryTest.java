package io.github.javamastery.exercises.android;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static io.github.javamastery.exercises.android.CourseScreen.*;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete CourseScreen state recovery first")
class CourseRecoveryTest {
    @Test
    void savesIdleDuringFirstLoadWithoutChangingTheOriginalScreen() {
        var original = new CourseScreen();
        original.refresh();
        var saved = original.saveState();

        assertEquals(Phase.LOADING, original.state().phase());
        assertEquals(new State(Phase.IDLE, List.of()), CourseScreen.restore(saved).state());
    }

    @Test
    void restoresTheErrorAndItsOldContentDuringOverlappingRefreshes() {
        var original = new CourseScreen();
        original.succeed(original.refresh(), List.of("Java"));
        original.fail(original.refresh());
        original.refresh();
        original.refresh();
        var restored = CourseScreen.restore(original.saveState());
        var rendered = new ArrayList<State>();
        restored.bind(rendered::add);

        assertEquals(List.of(new State(Phase.ERROR, List.of("Java"))), rendered);
        assertEquals(Phase.LOADING, original.state().phase());
    }

    @Test
    void newScreenCanCancelAndReloadWithoutConsumingAnOldRequest() {
        var previous = new CourseScreen();
        previous.succeed(previous.refresh(), List.of());
        var old = previous.refresh();
        var restored = CourseScreen.restore(previous.saveState());
        var worker = new ArrayDeque<Runnable>();
        var ui = new ArrayDeque<Runnable>();
        var loader = new CourseLoader(restored, () -> List.of("SQL"), worker::add, ui::add);
        var cancel = loader.refreshCancellable();
        worker.remove().run();
        cancel.run();
        ui.remove().run();
        assertEquals(new State(Phase.EMPTY, List.of()), restored.state());

        loader.refresh();
        restored.succeed(old, List.of("stale"));
        assertEquals(Phase.LOADING, restored.state().phase());
        worker.remove().run();
        ui.remove().run();
        assertEquals(new State(Phase.CONTENT, List.of("SQL")), restored.state());
    }

    @Test
    void refusesToRestoreLoadingWithoutARequest() {
        assertThrows(IllegalArgumentException.class,
                () -> CourseScreen.restore(new State(Phase.LOADING, List.of("Java"))));
    }
}
