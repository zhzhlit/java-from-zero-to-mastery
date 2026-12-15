package io.github.javamastery.flagship.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "course.stats.enabled", havingValue = "true", matchIfMissing = true)
class StatsScheduler {
    private final ProgressStats stats;

    StatsScheduler(ProgressStats stats) {
        this.stats = stats;
    }

    @Scheduled(fixedDelayString = "${course.stats.delay-ms:2000}")
    void run() {
        stats.refreshPending();
    }
}
