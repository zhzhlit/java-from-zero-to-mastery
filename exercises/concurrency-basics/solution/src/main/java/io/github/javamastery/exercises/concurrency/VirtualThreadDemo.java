package io.github.javamastery.exercises.concurrency;

import java.time.Duration;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

public class VirtualThreadDemo {
    public static void main(String[] args) throws Exception {
        int limit = 2;
        var resources = new ResourceLimitedTasks(limit);
        var tasks = new ArrayList<Callable<Boolean>>();
        for (int i = 0; i < 8; i++) {
            tasks.add(resources.wrap(() -> Thread.currentThread().isVirtual()));
        }
        var executor = Executors.newVirtualThreadPerTaskExecutor();
        try (executor) {
            var results = new BatchTaskRunner(executor).run(tasks, Duration.ofSeconds(3));
            System.out.println("Completed tasks: " + results.size());
            System.out.println("All tasks virtual: " + results.stream().allMatch(Boolean::booleanValue));
            System.out.println("Configured resource limit: " + limit);
        }
        System.out.println("Executor terminated: " + executor.isTerminated());
    }
}
