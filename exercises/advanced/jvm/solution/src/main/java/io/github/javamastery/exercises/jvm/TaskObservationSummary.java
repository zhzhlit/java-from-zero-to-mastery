package io.github.javamastery.exercises.jvm;

import jdk.jfr.consumer.RecordingFile;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

public record TaskObservationSummary(long count, long failures, Duration totalDuration, Duration longestDuration) {
    public TaskObservationSummary {
        Objects.requireNonNull(totalDuration, "totalDuration");
        Objects.requireNonNull(longestDuration, "longestDuration");
        if (count < 0 || failures < 0 || failures > count || totalDuration.isNegative()
                || longestDuration.isNegative() || longestDuration.compareTo(totalDuration) > 0
                || (count == 0 && !totalDuration.isZero())) {
            throw new IllegalArgumentException("Invalid observation summary");
        }
    }

    public static TaskObservationSummary read(Path path) throws IOException {
        Objects.requireNonNull(path, "path");
        long count = 0;
        long failures = 0;
        Duration total = Duration.ZERO;
        Duration longest = Duration.ZERO;
        try (var recording = new RecordingFile(path)) {
            while (recording.hasMoreEvents()) {
                var event = recording.readEvent();
                if (!event.getEventType().getName().equals(CourseOperationEvent.NAME)) {
                    continue;
                }
                count = Math.incrementExact(count);
                if (!event.getBoolean("succeeded")) {
                    failures = Math.incrementExact(failures);
                }
                Duration duration = event.getDuration();
                total = total.plus(duration);
                if (duration.compareTo(longest) > 0) {
                    longest = duration;
                }
            }
        }
        return new TaskObservationSummary(count, failures, total, longest);
    }
}
