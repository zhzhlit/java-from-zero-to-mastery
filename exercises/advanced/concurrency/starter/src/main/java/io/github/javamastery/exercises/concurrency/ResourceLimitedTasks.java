package io.github.javamastery.exercises.concurrency;

import java.util.concurrent.Callable;
import java.util.concurrent.Semaphore;

public final class ResourceLimitedTasks {
    private final Semaphore permits;

    public ResourceLimitedTasks(int limit) {
        if (limit < 1 || limit > 32) {
            throw new IllegalArgumentException("资源并发上限必须在 1 到 32 之间");
        }
        permits = new Semaphore(limit, true);
    }

    public <T> Callable<T> wrap(Callable<T> task) {
        throw new UnsupportedOperationException("练习：延迟执行任务，可中断地获取许可，仅在成功获取后 finally 归还");
    }
}
