package io.github.javamastery.exercises.concurrency;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@org.junit.jupiter.api.Disabled("练习：完成不可变快照发布后移除 @Disabled")
class PublishedCourseCatalogTest {
    @Test
    void startsWithAnImmutableEmptySnapshot() {
        var snapshot = new PublishedCourseCatalog().snapshot();
        assertEquals(0, snapshot.version());
        assertTrue(snapshot.courses().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.courses().put(1L, "tamper"));
    }

    @Test
    void publicationCopiesInputAndReturnsSamePublishedValue() {
        var catalog = new PublishedCourseCatalog();
        var input = new HashMap<>(Map.of(1L, "Java"));
        var published = catalog.publish(input);
        input.put(1L, "Changed");
        assertSame(published, catalog.snapshot());
        assertEquals(Map.of(1L, "Java"), published.courses());
        assertThrows(UnsupportedOperationException.class, () -> published.courses().clear());
    }

    @Test
    void laterPublicationDoesNotChangeRetainedSnapshot() {
        var catalog = new PublishedCourseCatalog();
        var first = catalog.publish(Map.of(1L, "Java"));
        var second = catalog.publish(Map.of(2L, "Redis"));
        assertEquals(1, first.version());
        assertEquals(Map.of(1L, "Java"), first.courses());
        assertEquals(2, second.version());
        assertEquals(Map.of(2L, "Redis"), second.courses());
    }

    @Test
    void invalidReplacementDoesNotAdvanceVersionOrReplaceReference() {
        var catalog = new PublishedCourseCatalog();
        var before = catalog.publish(Map.of(1L, "Java"));
        assertThrows(NullPointerException.class, () -> catalog.publish(null));
        assertThrows(IllegalArgumentException.class, () -> catalog.publish(Map.of(0L, "Invalid")));
        assertThrows(IllegalArgumentException.class, () -> catalog.publish(Map.of(1L, " ")));
        assertThrows(IllegalArgumentException.class, () -> catalog.publish(Map.of(1L, "x".repeat(201))));
        Map<Long, String> nullable = new HashMap<>();
        nullable.put(1L, null);
        assertThrows(NullPointerException.class, () -> catalog.publish(nullable));
        var excessive = new HashMap<Long, String>();
        for (long id = 1; id <= 1001; id++) excessive.put(id, "Course");
        assertThrows(IllegalArgumentException.class, () -> catalog.publish(excessive));
        assertSame(before, catalog.snapshot());
        assertEquals(2, catalog.publish(Map.of()).version());
    }

    @Test
    void concurrentPublishersDoNotLoseVersions() throws Exception {
        var catalog = new PublishedCourseCatalog();
        CountDownLatch ready = new CountDownLatch(2);
        Callable<List<Long>> writer = () -> {
            ready.countDown();
            assertTrue(ready.await(2, TimeUnit.SECONDS));
            var versions = new java.util.ArrayList<Long>();
            for (int n = 0; n < 100; n++) versions.add(catalog.publish(Map.of(1L, "Java")).version());
            return versions;
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var futures = executor.invokeAll(List.of(writer, writer), 4, TimeUnit.SECONDS);
            Set<Long> versions = java.util.stream.Stream.concat(futures.getFirst().get().stream(), futures.getLast().get().stream())
                    .collect(Collectors.toSet());
            assertEquals(200, versions.size());
            assertEquals(200, catalog.snapshot().version());
        }
    }

    @Test
    void readersUseOneCoherentValueWhileWriterReplacesWholeSnapshot() throws Exception {
        var catalog = new PublishedCourseCatalog();
        CountDownLatch ready = new CountDownLatch(2);
        Callable<Integer> writer = () -> {
            ready.countDown();
            assertTrue(ready.await(2, TimeUnit.SECONDS));
            for (int version = 1; version <= 200; version++) catalog.publish(Map.of(1L, "v" + version));
            return 200;
        };
        Callable<Integer> reader = () -> {
            ready.countDown();
            assertTrue(ready.await(2, TimeUnit.SECONDS));
            for (int n = 0; n < 2000; n++) {
                var snapshot = catalog.snapshot();
                if (snapshot.version() == 0) assertTrue(snapshot.courses().isEmpty());
                else assertEquals("v" + snapshot.version(), snapshot.courses().get(1L));
            }
            return 2000;
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var futures = executor.invokeAll(List.of(writer, reader), 4, TimeUnit.SECONDS);
            assertEquals(200, futures.getFirst().get());
            assertEquals(2000, futures.getLast().get());
        }
        assertEquals(200, catalog.snapshot().version());
    }

    @Test
    void valueConstructorRejectsNegativeVersionAndCopiesCallerMap() {
        assertThrows(IllegalArgumentException.class, () -> new PublishedCourseCatalog.Snapshot(-1, Map.of()));
        var input = new HashMap<>(Map.of(1L, "Java"));
        var snapshot = new PublishedCourseCatalog.Snapshot(1, input);
        input.clear();
        assertEquals(Map.of(1L, "Java"), snapshot.courses());
    }

    @Test
    void differentCatalogsDoNotSharePublicationState() {
        var first = new PublishedCourseCatalog();
        var second = new PublishedCourseCatalog();
        first.publish(Map.of(1L, "Java"));
        assertEquals(0, second.snapshot().version());
        assertTrue(second.snapshot().courses().isEmpty());
    }
}
