package io.github.javamastery.exercises.android;

import java.util.List;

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

    public State state() {
        return state;
    }

    public Request refresh() {
        active = new Request();
        state = new State(Phase.LOADING, state.titles());
        return active;
    }

    public void succeed(Request request, List<String> titles) {
        // Identity also rejects callbacks from a different screen instance.
        if (active == null || active != request) return;
        state = new State(titles.isEmpty() ? Phase.EMPTY : Phase.CONTENT, titles);
        active = null;
    }

    public void fail(Request request) {
        if (active == null || active != request) return;
        state = new State(Phase.ERROR, state.titles());
        active = null;
    }
}
