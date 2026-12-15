package io.github.javamastery.flagship.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.JedisPooled;

@Configuration
@ConditionalOnProperty(name = "course.cache.enabled", havingValue = "true")
class CourseRedisConfig {
    @Bean(destroyMethod = "close")
    JedisPooled courseRedis(@Value("${course.cache.port:16389}") int port) {
        if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid course.cache.port");
        var client = DefaultJedisClientConfig.builder()
                .connectionTimeoutMillis(250).socketTimeoutMillis(250).build();
        return new JedisPooled(new HostAndPort("127.0.0.1", port), client);
    }
}
