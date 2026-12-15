package io.github.javamastery.exercises.advanced;

import io.github.javamastery.exercises.concurrency.PublishedCourseCatalog;
import io.github.javamastery.exercises.concurrency.ResourceLimitedTasks;
import io.github.javamastery.exercises.jvm.CourseOperationEvent;
import io.github.javamastery.exercises.jvm.TaskObservationSummary;
import jdk.jfr.Recording;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(15)
@Disabled("完成 Java 高级综合复盘后启用")
class CoursePreviewServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void preservesRequestOrderDuplicatesAndEmptyBatchWithoutOwningExecutor() throws Exception {
        var catalog = catalog();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var service = new CoursePreviewService(catalog, new ResourceLimitedTasks(2), (id, title) -> {
                assertTrue(Thread.currentThread().isVirtual());
                return "Details: " + title;
            }, executor);
            var batch = service.preview(List.of(2L, 1L, 2L), Duration.ofSeconds(3));
            assertEquals(1, batch.catalogVersion());
            assertEquals(List.of("JVM", "Java", "JVM"), batch.previews().stream().map(PreviewBatch.Preview::title).toList());
            assertEquals("Details: JVM", batch.previews().getFirst().details());
            assertTrue(service.preview(List.of(), Duration.ofSeconds(3)).previews().isEmpty());
            assertThrows(UnsupportedOperationException.class, () -> batch.previews().clear());
            assertFalse(executor.isShutdown());
        }
    }

    @Test
    void retainsSingleSnapshotWhileCatalogIsReplacedDuringLookup() throws Exception {
        var catalog = catalog();
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                var service = new CoursePreviewService(catalog, new ResourceLimitedTasks(1), (id, title) -> {
                    entered.countDown();
                    release.await();
                    return title;
                }, executor);
                var request = executor.submit(() -> service.preview(List.of(1L, 2L), Duration.ofSeconds(5)));
                assertTrue(entered.await(3, TimeUnit.SECONDS));
                catalog.publish(Map.of(1L, "New Java", 2L, "New JVM"));
                release.countDown();
                var batch = request.get(3, TimeUnit.SECONDS);
                assertEquals(1, batch.catalogVersion());
                assertEquals(List.of("Java", "JVM"), batch.previews().stream().map(PreviewBatch.Preview::title).toList());
                assertEquals(2, catalog.snapshot().version());
            } finally {
                release.countDown();
            }
        }
    }

    @Test
    void sharesResourceCapacityAcrossConcurrentBatches() throws Exception {
        var active = new AtomicInteger();
        var peak = new AtomicInteger();
        var entered = new CountDownLatch(2);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var requests = new ArrayList<Future<PreviewBatch>>();
            try {
                var service = new CoursePreviewService(catalog(), new ResourceLimitedTasks(2), (id, title) -> {
                    int current = active.incrementAndGet();
                    peak.accumulateAndGet(current, Math::max);
                    entered.countDown();
                    try {
                        release.await();
                        return title;
                    } finally {
                        active.decrementAndGet();
                    }
                }, executor);
                for (int i = 0; i < 2; i++) {
                    requests.add(executor.submit(() -> service.preview(List.of(1L, 2L, 1L), Duration.ofSeconds(5))));
                }
                assertTrue(entered.await(3, TimeUnit.SECONDS));
                assertEquals(2, active.get());
            } finally {
                release.countDown();
            }
            for (var request : requests) {
                assertEquals(3, request.get(3, TimeUnit.SECONDS).previews().size());
            }
            assertEquals(2, peak.get());
            assertEquals(0, active.get());
        }
    }

    @Test
    void propagatesLookupFailureReleasesPermitAndRecordsOutcome() throws Exception {
        var calls = new AtomicInteger();
        var failure = new IOException("lookup failed");
        Path file = tempDir.resolve("preview.jfr");
        try (var recording = new Recording(); var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            recording.enable(CourseOperationEvent.class).withThreshold(Duration.ZERO).withoutStackTrace();
            recording.start();
            var service = new CoursePreviewService(catalog(), new ResourceLimitedTasks(1), (id, title) -> {
                if (calls.getAndIncrement() == 0) throw failure;
                return "recovered";
            }, executor);
            assertSame(failure, assertThrows(ExecutionException.class,
                    () -> service.preview(List.of(1L), Duration.ofSeconds(3))).getCause());
            assertEquals("recovered", service.preview(List.of(1L), Duration.ofSeconds(3)).previews().getFirst().details());
            recording.stop();
            recording.dump(file);
        }
        var summary = TaskObservationSummary.read(file);
        assertEquals(2, summary.count());
        assertEquals(1, summary.failures());
    }

    @Test
    void batchTimeoutRequestsCancellationAndLeavesBorrowedExecutorUsable() throws Exception {
        var entered = new CountDownLatch(1);
        var exited = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var service = new CoursePreviewService(catalog(), new ResourceLimitedTasks(1), (id, title) -> {
                entered.countDown();
                try {
                    release.await();
                    return title;
                } finally {
                    exited.countDown();
                }
            }, executor);
            try {
                assertThrows(TimeoutException.class, () -> service.preview(List.of(1L, 2L), Duration.ofSeconds(1)));
                assertTrue(entered.await(3, TimeUnit.SECONDS));
                assertTrue(exited.await(3, TimeUnit.SECONDS));
                assertFalse(executor.isShutdown());
            } finally {
                release.countDown();
            }
            assertEquals(1, service.preview(List.of(1L), Duration.ofSeconds(3)).previews().size());
        }
    }

    @Test
    void validatesRequestsBeforeCallingLookup() {
        var calls = new AtomicInteger();
        var catalog = catalog();
        var resources = new ResourceLimitedTasks(1);
        CoursePreviewService.DetailsLookup lookup = (id, title) -> Integer.toString(calls.incrementAndGet());
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            assertThrows(NullPointerException.class, () -> new CoursePreviewService(null, resources, lookup, executor));
            assertThrows(NullPointerException.class, () -> new CoursePreviewService(catalog, null, lookup, executor));
            assertThrows(NullPointerException.class, () -> new CoursePreviewService(catalog, resources, null, executor));
            assertThrows(NullPointerException.class, () -> new CoursePreviewService(catalog, resources, lookup, null));
            var service = new CoursePreviewService(catalog, resources, lookup, executor);
            assertThrows(NullPointerException.class, () -> service.preview(null, Duration.ofSeconds(1)));
            assertThrows(NullPointerException.class, () -> service.preview(Arrays.asList(1L, null), Duration.ofSeconds(1)));
            for (var ids : List.of(List.of(0L), List.of(-1L), List.of(1L, 3L), Collections.nCopies(1001, 1L))) {
                assertThrows(IllegalArgumentException.class, () -> service.preview(ids, Duration.ofSeconds(1)));
            }
            assertThrows(NullPointerException.class, () -> service.preview(List.of(1L), null));
            for (var timeout : List.of(Duration.ZERO, Duration.ofSeconds(-1), Duration.ofSeconds(61))) {
                assertThrows(IllegalArgumentException.class, () -> service.preview(List.of(1L), timeout));
            }
            assertEquals(0, calls.get());
        }
    }

    @Test
    void rejectionDoesNotMutatePublishedCatalogOrInvokeLookup() {
        var catalog = catalog();
        var calls = new AtomicInteger();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var service = new CoursePreviewService(catalog, new ResourceLimitedTasks(1),
                    (id, title) -> Integer.toString(calls.incrementAndGet()), executor);
            executor.shutdown();
            assertThrows(RejectedExecutionException.class, () -> service.preview(List.of(1L), Duration.ofSeconds(3)));
            assertEquals(0, calls.get());
            assertEquals(1, catalog.snapshot().version());
            assertEquals("Java", catalog.snapshot().courses().get(1L));
        }
    }

    @Test
    void batchModelCopiesInputAndRejectsInvalidValues() {
        var previews = new ArrayList<>(List.of(new PreviewBatch.Preview(1, "Java", "details")));
        var batch = new PreviewBatch(1, previews);
        previews.clear();
        assertEquals(1, batch.previews().size());
        assertThrows(UnsupportedOperationException.class, () -> batch.previews().clear());
        assertThrows(IllegalArgumentException.class, () -> new PreviewBatch(-1, List.of()));
        assertThrows(NullPointerException.class, () -> new PreviewBatch(0, null));
        assertThrows(IllegalArgumentException.class, () -> new PreviewBatch.Preview(0, "Java", "details"));
        assertThrows(IllegalArgumentException.class, () -> new PreviewBatch.Preview(1, " ", "details"));
        assertThrows(NullPointerException.class, () -> new PreviewBatch.Preview(1, null, "details"));
        assertThrows(NullPointerException.class, () -> new PreviewBatch.Preview(1, "Java", null));
    }

    private static PublishedCourseCatalog catalog() {
        var catalog = new PublishedCourseCatalog();
        catalog.publish(Map.of(1L, "Java", 2L, "JVM"));
        return catalog;
    }
}
