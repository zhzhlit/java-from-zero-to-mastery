package io.github.javamastery.exercises.jvm;

import java.util.Objects;
import java.util.concurrent.Callable;

public final class ObservedTasks {
    public enum Operation {
        COURSE_LOOKUP,
        CATALOG_REFRESH
    }

    private ObservedTasks() {
    }

    public static <T> T call(Operation operation, Callable<T> task) throws Exception {
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(task, "task");
        var event = new CourseOperationEvent();
        event.operation = operation.name();
        event.begin();
        try {
            T result = task.call();
            event.succeeded = true;
            return result;
        } finally {
            event.end();
            if (event.shouldCommit()) {
                event.commit();
            }
        }
    }
}
