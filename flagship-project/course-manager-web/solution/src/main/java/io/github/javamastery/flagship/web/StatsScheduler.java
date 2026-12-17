package io.github.javamastery.flagship.web;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.JedisPooled;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "course.stats.enabled", havingValue = "true", matchIfMissing = true)
class StatsScheduler {
    private final ProgressStats stats;
    private final JedisPooled redis;

    StatsScheduler(ProgressStats stats, @Value("${course.stats.stream-port:0}") int port) {
        this.stats = stats;
        if (port < 0 || port > 65535) throw new IllegalArgumentException("Invalid course.stats.stream-port");
        redis = port == 0 ? null : new JedisPooled(new HostAndPort("127.0.0.1", port),
                DefaultJedisClientConfig.builder().connectionTimeoutMillis(500).socketTimeoutMillis(500).build());
    }

    @PreDestroy
    void close() {
        if (redis != null) redis.close();
    }

    @Scheduled(fixedDelayString = "${course.stats.delay-ms:2000}")
    void run() {
        if (redis == null) stats.refreshPending();
        else new StatsStream(redis, "course:stats:v1").run(stats);
    }
}
