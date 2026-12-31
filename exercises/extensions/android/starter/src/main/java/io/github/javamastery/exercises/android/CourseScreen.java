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
    private Consumer<State> renderer;
    private Object binding;

    public Runnable bind(Consumer<State> view) {
        throw new UnsupportedOperationException("Render the current state and return a binding-specific detach action");
    }

    public State saveState() {
        throw new UnsupportedOperationException("Save the last phase that can be restored without a request");
    }

    public static CourseScreen restore(State saved) {
        throw new UnsupportedOperationException("Restore the saved snapshot into a fresh model");
    }

    public State state() {
        return state;
    }

    public void cancel(Request request) {
        throw new UnsupportedOperationException("Restore the last non-loading state only for the active request");
    }

    public Request refresh() {
        throw new UnsupportedOperationException("Start a request and retain the visible titles");
    }

    public void succeed(Request request, List<String> titles) {
        throw new UnsupportedOperationException("Accept only the current request and snapshot its titles");
    }

    public void fail(Request request) {
        throw new UnsupportedOperationException("Ignore stale failures and retain the last successful list");
    }
}
