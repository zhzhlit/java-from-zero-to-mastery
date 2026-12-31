package io.github.javamastery.exercises.android;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

// The UI thread owns this model and delivers callbacks serially.
public final class CourseScreen {
    public enum Phase { IDLE, LOADING, CONTENT, EMPTY, ERROR }

    public record State(Phase phase, List<String> titles) {
        public State {
            titles = List.copyOf(titles);
        }
    }

    public static final class Request {
        private Request() {}
    }

    private State state = new State(Phase.IDLE, List.of());
    private Request active;
    private Phase beforeRefresh;
    private Consumer<State> renderer;
    private Object binding;

    public Runnable bind(Consumer<State> view) {
        Objects.requireNonNull(view);
        // A reused callback can belong to two different view lifetimes.
        var token = new Object();
        binding = token;
        renderer = view;
        try {
            view.accept(state);
        } catch (RuntimeException | Error failure) {
            detach(token);
            throw failure;
        }
        return () -> detach(token);
    }

    private void detach(Object token) {
        if (binding == token) {
            binding = null;
            renderer = null;
        }
    }

    private void publish(State next) {
        state = next;
        if (renderer != null) renderer.accept(next);
    }

    public State saveState() {
        // The in-flight request belongs to this instance and cannot be restored.
        return active == null ? state : new State(beforeRefresh, state.titles());
    }

    public static CourseScreen restore(State saved) {
        Objects.requireNonNull(saved);
        Objects.requireNonNull(saved.phase());
        if (saved.phase() == Phase.LOADING) {
            throw new IllegalArgumentException("Cannot restore an in-flight request");
        }
        var screen = new CourseScreen();
        screen.state = saved;
        return screen;
    }

    public State state() {
        return state;
    }

    public void cancel(Request request) {
        if (active == null || active != request) return;
        active = null;
        publish(new State(beforeRefresh, state.titles()));
    }

    public Request refresh() {
        // Overlapping refreshes share the last stable phase, never another LOADING state.
        if (active == null) beforeRefresh = state.phase();
        var request = new Request();
        active = request;
        publish(new State(Phase.LOADING, state.titles()));
        return request;
    }

    public void succeed(Request request, List<String> titles) {
        // Identity also rejects callbacks from a different screen instance.
        if (active == null || active != request) return;
        var next = new State(titles.isEmpty() ? Phase.EMPTY : Phase.CONTENT, titles);
        // A render callback can start another refresh, so finish this one first.
        active = null;
        publish(next);
    }

    public void fail(Request request) {
        if (active == null || active != request) return;
        active = null;
        publish(new State(Phase.ERROR, state.titles()));
    }
}
