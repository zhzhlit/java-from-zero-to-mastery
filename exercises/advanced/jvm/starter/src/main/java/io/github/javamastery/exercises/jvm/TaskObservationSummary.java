package io.github.javamastery.exercises.jvm;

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
        throw new UnsupportedOperationException("练习：逐条读取可信 JFR 文件，只汇总本练习事件并传播 I/O 错误");
    }
}
