package io.github.javamastery.exercises.jvm;

import jdk.jfr.Event;
import jdk.jfr.Name;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;

import static io.github.javamastery.exercises.jvm.ObservedTasks.Operation.CATALOG_REFRESH;
import static io.github.javamastery.exercises.jvm.ObservedTasks.Operation.COURSE_LOOKUP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Disabled("完成 JFR 任务观察与汇总读取后启用")
class JfrObservationTest {
    @TempDir
    Path tempDir;

    @Test
    void recordsValuesIncludingNullAndAggregatesActualEventDurations() throws Exception {
        Path path = record(true, () -> {
            assertEquals("Java", ObservedTasks.call(COURSE_LOOKUP, () -> "Java"));
            assertNull(ObservedTasks.call(CATALOG_REFRESH, () -> null));
            return null;
        });
        var events = taskEvents(path);
        assertEquals(2, events.size());
        Duration total = events.stream().map(RecordedEvent::getDuration).reduce(Duration.ZERO, Duration::plus);
        Duration longest = events.stream().map(RecordedEvent::getDuration).max(Duration::compareTo).orElseThrow();
        assertEquals(new TaskObservationSummary(2, 0, total, longest), TaskObservationSummary.read(path));
        assertTrue(events.stream().allMatch(event -> !event.getDuration().isNegative()));
    }

    @Test
    void recordsFailureWithoutReplacingCheckedExceptionOrError() throws Exception {
        var failure = new IOException("sample failure");
        var error = new AssertionError("sample error");
        Path path = record(true, () -> {
            assertSame(failure, assertThrows(IOException.class,
                    () -> ObservedTasks.call(COURSE_LOOKUP, () -> { throw failure; })));
            assertSame(error, assertThrows(AssertionError.class,
                    () -> ObservedTasks.call(CATALOG_REFRESH, () -> { throw error; })));
            return null;
        });
        var summary = TaskObservationSummary.read(path);
        assertEquals(2, summary.count());
        assertEquals(2, summary.failures());
    }

    @Test
    void disabledRecordingStillExecutesTaskAndPropagatesFailure() throws Exception {
        var calls = new AtomicInteger();
        var failure = new IOException("not recorded");
        Path path = record(false, () -> {
            assertEquals(1, ObservedTasks.call(COURSE_LOOKUP, calls::incrementAndGet));
            assertSame(failure, assertThrows(IOException.class,
                    () -> ObservedTasks.call(CATALOG_REFRESH, () -> { throw failure; })));
            return null;
        });
        assertEquals(1, calls.get());
        assertEquals(new TaskObservationSummary(0, 0, Duration.ZERO, Duration.ZERO), TaskObservationSummary.read(path));
    }

    @Test
    void validatesBeforeExecutingOrEmittingTaskEvent() throws Exception {
        var calls = new AtomicInteger();
        Path path = record(true, () -> {
            assertThrows(NullPointerException.class, () -> ObservedTasks.call(null, calls::incrementAndGet));
            assertThrows(NullPointerException.class, () -> ObservedTasks.call(COURSE_LOOKUP, null));
            return null;
        });
        assertEquals(0, calls.get());
        assertEquals(0, TaskObservationSummary.read(path).count());
    }

    @Test
    void ignoresUnrelatedEventsAndHandlesEmptyTaskRecording() throws Exception {
        Path empty = record(true, () -> null);
        assertEquals(new TaskObservationSummary(0, 0, Duration.ZERO, Duration.ZERO), TaskObservationSummary.read(empty));
        Path path = Files.createTempFile(tempDir, "unrelated-", ".jfr");
        try (var recording = new Recording()) {
            recording.enable(UnrelatedEvent.class).withoutStackTrace();
            recording.start();
            new UnrelatedEvent().commit();
            recording.stop();
            recording.dump(path);
        }
        assertTrue(RecordingFile.readAllEvents(path).stream()
                .anyMatch(event -> event.getEventType().getName().equals("learning.Unrelated")));
        assertEquals(0, TaskObservationSummary.read(path).count());
    }

    @Test
    void rejectsInconsistentSummaryValues() {
        Duration one = Duration.ofNanos(1);
        assertThrows(IllegalArgumentException.class, () -> new TaskObservationSummary(-1, 0, one, one));
        assertThrows(IllegalArgumentException.class, () -> new TaskObservationSummary(1, -1, one, one));
        assertThrows(IllegalArgumentException.class, () -> new TaskObservationSummary(1, 2, one, one));
        assertThrows(IllegalArgumentException.class, () -> new TaskObservationSummary(1, 0, one.negated(), Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new TaskObservationSummary(1, 0, one, one.negated()));
        assertThrows(IllegalArgumentException.class, () -> new TaskObservationSummary(1, 0, one, one.plusNanos(1)));
        assertThrows(IllegalArgumentException.class, () -> new TaskObservationSummary(0, 0, one, one));
        assertThrows(NullPointerException.class, () -> new TaskObservationSummary(0, 0, null, Duration.ZERO));
        assertThrows(NullPointerException.class, () -> new TaskObservationSummary(0, 0, Duration.ZERO, null));
    }

    @Test
    void exposesMissingAndCorruptRecordingFailures() throws Exception {
        assertThrows(NullPointerException.class, () -> TaskObservationSummary.read(null));
        assertThrows(IOException.class, () -> TaskObservationSummary.read(tempDir.resolve("missing.jfr")));
        Path corrupt = Files.writeString(tempDir.resolve("corrupt.jfr"), "not a JFR recording");
        assertThrows(IOException.class, () -> TaskObservationSummary.read(corrupt));
    }

    @Test
    void recordsOnlyFixedOperationLabelAndOutcomeAsCustomPayload() throws Exception {
        Path path = record(true, () -> ObservedTasks.call(COURSE_LOOKUP, () -> "private return value"));
        var events = taskEvents(path);
        assertEquals(1, events.size());
        var event = events.getFirst();
        assertEquals("COURSE_LOOKUP", event.getString("operation"));
        assertTrue(event.getBoolean("succeeded"));
        assertNull(event.getStackTrace());
        var customFields = event.getFields().stream().map(field -> field.getName())
                .filter(name -> !List.of("startTime", "duration", "eventThread", "stackTrace").contains(name)).toList();
        assertEquals(2, customFields.size());
        assertTrue(customFields.containsAll(List.of("operation", "succeeded")));
        assertFalse(event.hasField("result"));
        assertFalse(event.hasField("exceptionMessage"));
    }

    private Path record(boolean enabled, Callable<?> work) throws Exception {
        Path path = Files.createTempFile(tempDir, "observations-", ".jfr");
        try (var recording = new Recording()) {
            if (enabled) {
                recording.enable(CourseOperationEvent.class).withThreshold(Duration.ZERO).withoutStackTrace();
            } else {
                recording.disable(CourseOperationEvent.class);
            }
            recording.setMaxSize(2 * 1024 * 1024L);
            recording.start();
            work.call();
            recording.stop();
            recording.dump(path);
        }
        return path;
    }

    private static List<RecordedEvent> taskEvents(Path path) throws IOException {
        return RecordingFile.readAllEvents(path).stream()
                .filter(event -> event.getEventType().getName().equals(CourseOperationEvent.NAME)).toList();
    }

    @Name("learning.Unrelated")
    public static class UnrelatedEvent extends Event {
    }
}
