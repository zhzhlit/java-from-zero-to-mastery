package io.github.javamastery.exercises.concurrency;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(10)
@Disabled("完成虚拟线程与资源限流练习后启用")
class ResourceLimitedTasksTest {
    @Test
    void runsVirtualTasksWithOrderedResultsIncludingNull() throws Exception {
        var resources = new ResourceLimitedTasks(2);
        var executor = Executors.newVirtualThreadPerTaskExecutor();
        try (executor) {
            List<Callable<String>> tasks = List.of(resources.wrap(() -> {
                assertTrue(Thread.currentThread().isVirtual());
                return "Java";
            }), resources.wrap(() -> {
                assertTrue(Thread.currentThread().isVirtual());
                return null;
            }), resources.wrap(() -> {
                assertTrue(Thread.currentThread().isVirtual());
                return "JVM";
            }));
            var result = new BatchTaskRunner(executor).run(tasks, Duration.ofSeconds(3));
            assertEquals(Arrays.asList("Java", null, "JVM"), result);
            assertThrows(UnsupportedOperationException.class, () -> result.add("extra"));
        }
        assertTrue(executor.isTerminated());
    }

    @Test
    void boundsResourceUseWithoutBoundingVirtualThreadCreation() throws Exception {
        var resources = new ResourceLimitedTasks(3);
        var active = new AtomicInteger();
        var peak = new AtomicInteger();
        var started = new CountDownLatch(3);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = new ArrayList<Future<Integer>>();
            try {
                for (int i = 0; i < 12; i++) {
                    final int index = i;
                    futures.add(executor.submit(resources.wrap(() -> {
                        assertTrue(Thread.currentThread().isVirtual());
                        int current = active.incrementAndGet();
                        peak.accumulateAndGet(current, Math::max);
                        started.countDown();
                        try {
                            release.await();
                            return index;
                        } finally {
                            active.decrementAndGet();
                        }
                    })));
                }
                assertTrue(started.await(3, TimeUnit.SECONDS));
                assertEquals(3, active.get());
            } finally {
                release.countDown();
            }
            for (int i = 0; i < futures.size(); i++) {
                assertEquals(i, futures.get(i).get(3, TimeUnit.SECONDS));
            }
            assertEquals(3, peak.get());
            assertEquals(0, active.get());
        }
    }

    @Test
    void releasesAfterCheckedExceptionAndErrorWithoutChangingCause() throws Exception {
        var resources = new ResourceLimitedTasks(1);
        var failure = new IOException("lookup failed");
        var error = new AssertionError("sample error");
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var failed = executor.submit(resources.wrap(() -> { throw failure; }));
            assertSame(failure, assertThrows(ExecutionException.class,
                    () -> failed.get(3, TimeUnit.SECONDS)).getCause());
            var errored = executor.submit(resources.wrap(() -> { throw error; }));
            assertSame(error, assertThrows(ExecutionException.class,
                    () -> errored.get(3, TimeUnit.SECONDS)).getCause());
            assertEquals("next", executor.submit(resources.wrap(() -> "next")).get(3, TimeUnit.SECONDS));
        }
    }

    @Test
    void interruptedAcquireDoesNotInvokeBodyOrCreateExtraPermit() throws Exception {
        var resources = new ResourceLimitedTasks(1);
        var holding = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var calls = new AtomicInteger();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                var holder = executor.submit(resources.wrap(() -> {
                    holding.countDown();
                    release.await();
                    return "held";
                }));
                assertTrue(holding.await(3, TimeUnit.SECONDS));
                var interrupted = executor.submit(() -> {
                    Thread.currentThread().interrupt();
                    assertThrows(InterruptedException.class, () -> resources.wrap(calls::incrementAndGet).call());
                    assertFalse(Thread.currentThread().isInterrupted());
                    return "interrupted";
                });
                assertEquals("interrupted", interrupted.get(3, TimeUnit.SECONDS));
                assertEquals(0, calls.get());
                var probe = executor.submit(resources.wrap(calls::incrementAndGet));
                assertThrows(TimeoutException.class, () -> probe.get(100, TimeUnit.MILLISECONDS));
                release.countDown();
                assertEquals("held", holder.get(3, TimeUnit.SECONDS));
                assertEquals(1, probe.get(3, TimeUnit.SECONDS));
            } finally {
                release.countDown();
            }
        }
    }

    @Test
    void cancellationOfWaitingTaskDoesNotRunItsBody() throws Exception {
        var resources = new ResourceLimitedTasks(1);
        var holding = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var attempting = new CountDownLatch(1);
        var exited = new CountDownLatch(1);
        var calls = new AtomicInteger();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                var holder = executor.submit(resources.wrap(() -> {
                    holding.countDown();
                    release.await();
                    return "held";
                }));
                assertTrue(holding.await(3, TimeUnit.SECONDS));
                var waiting = executor.submit(() -> {
                    attempting.countDown();
                    try {
                        return resources.wrap(calls::incrementAndGet).call();
                    } finally {
                        exited.countDown();
                    }
                });
                assertTrue(attempting.await(3, TimeUnit.SECONDS));
                assertTrue(waiting.cancel(true));
                assertTrue(exited.await(3, TimeUnit.SECONDS));
                assertThrows(CancellationException.class, waiting::get);
                assertEquals(0, calls.get());
                release.countDown();
                holder.get(3, TimeUnit.SECONDS);
                assertEquals(1, executor.submit(resources.wrap(calls::incrementAndGet)).get(3, TimeUnit.SECONDS));
            } finally {
                release.countDown();
            }
        }
    }

    @Test
    void runningTaskKeepsPermitUntilItsBodyExitsOnCancellation() throws Exception {
        var resources = new ResourceLimitedTasks(1);
        var entered = new CountDownLatch(1);
        var interruptObserved = new CountDownLatch(1);
        var exited = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                var running = executor.submit(resources.wrap(() -> {
                    entered.countDown();
                    try {
                        release.await();
                        return "done";
                    } catch (InterruptedException interruption) {
                        // Deliberately postpone exit to distinguish cancellation from termination.
                        interruptObserved.countDown();
                        release.await();
                        throw interruption;
                    } finally {
                        exited.countDown();
                    }
                }));
                assertTrue(entered.await(3, TimeUnit.SECONDS));
                assertTrue(running.cancel(true));
                assertTrue(interruptObserved.await(3, TimeUnit.SECONDS));
                assertThrows(CancellationException.class, running::get);
                var next = executor.submit(resources.wrap(() -> "next"));
                assertThrows(TimeoutException.class, () -> next.get(100, TimeUnit.MILLISECONDS));
                release.countDown();
                assertTrue(exited.await(3, TimeUnit.SECONDS));
                assertEquals("next", next.get(3, TimeUnit.SECONDS));
            } finally {
                release.countDown();
            }
        }
    }

    @Test
    void sharesLimitAcrossExecutorsButNotAcrossInstances() throws Exception {
        var shared = new ResourceLimitedTasks(1);
        var separate = new ResourceLimitedTasks(1);
        var holding = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var first = Executors.newVirtualThreadPerTaskExecutor();
             var second = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                var holder = first.submit(shared.wrap(() -> {
                    holding.countDown();
                    release.await();
                    return "first";
                }));
                assertTrue(holding.await(3, TimeUnit.SECONDS));
                var waiting = second.submit(shared.wrap(() -> "shared"));
                assertEquals("independent", second.submit(separate.wrap(() -> "independent")).get(3, TimeUnit.SECONDS));
                assertThrows(TimeoutException.class, () -> waiting.get(100, TimeUnit.MILLISECONDS));
                release.countDown();
                assertEquals("first", holder.get(3, TimeUnit.SECONDS));
                assertEquals("shared", waiting.get(3, TimeUnit.SECONDS));
            } finally {
                release.countDown();
            }
        }
    }

    @Test
    void validatesInputsAndWrapsLazilyForEachInvocation() throws Exception {
        for (int invalid : new int[]{-1, 0, 33}) {
            assertThrows(IllegalArgumentException.class, () -> new ResourceLimitedTasks(invalid));
        }
        var resources = new ResourceLimitedTasks(32);
        assertThrows(NullPointerException.class, () -> resources.wrap(null));
        var calls = new AtomicInteger();
        var wrapped = resources.wrap(calls::incrementAndGet);
        assertEquals(0, calls.get());
        assertEquals(1, wrapped.call());
        assertEquals(2, wrapped.call());
    }
}
