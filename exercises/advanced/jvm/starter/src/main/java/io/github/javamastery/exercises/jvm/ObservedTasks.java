package io.github.javamastery.exercises.jvm;

import java.util.concurrent.Callable;

public final class ObservedTasks {
    public enum Operation {
        COURSE_LOOKUP,
        CATALOG_REFRESH
    }

    private ObservedTasks() {
    }

    public static <T> T call(Operation operation, Callable<T> task) throws Exception {
        throw new UnsupportedOperationException("练习：校验输入，执行任务并在 finally 结束和提交 JFR 事件");
    }
}
