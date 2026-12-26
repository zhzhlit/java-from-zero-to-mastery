package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.exceptions.JedisException;

@Component
class CourseDetailCache {
    private static final Logger log = LoggerFactory.getLogger(CourseDetailCache.class);
    private final CourseService courses;
    private final Optional<JedisPooled> redis;
    private final ObjectMapper mapper;
    private final String prefix;
    private final ConcurrentHashMap<String, CompletableFuture<CourseData.Detail>> inFlight = new ConcurrentHashMap<>();

    CourseDetailCache(CourseService courses, Optional<JedisPooled> redis, ObjectMapper mapper,
                      @Value("${course.cache.namespace:${spring.application.name}}") String namespace) {
        this.courses = courses;
        this.redis = redis;
        this.mapper = mapper;
        this.prefix = namespace + ":detail:v1:";
    }

    CourseData.Detail find(String input) {
        if (redis.isEmpty()) return courses.detail(input);
        String code = input.strip().toUpperCase(Locale.ROOT);
        var current = new CompletableFuture<CourseData.Detail>();
        var existing = inFlight.putIfAbsent(code, current);
        if (existing != null) {
            try {
                return existing.join();
            } catch (CompletionException failure) {
                // Keep the same HTTP error mapping for the leader and its followers.
                if (failure.getCause() instanceof RuntimeException cause) throw cause;
                if (failure.getCause() instanceof Error cause) throw cause;
                throw failure;
            }
        }
        try {
            var detail = load(code);
            current.complete(detail);
            return detail;
        } catch (RuntimeException | Error failure) {
            current.completeExceptionally(failure);
            throw failure;
        } finally {
            inFlight.remove(code, current);
        }
    }

    private CourseData.Detail load(String code) {
        String key = prefix + code;
        var client = redis.get();
        try {
            String json = client.get(key);
            if (json != null) {
                var hit = mapper.readValue(json, CourseData.Detail.class);
                if (hit != null && code.equals(hit.code()) && hit.title() != null
                        && hit.level() != null && hit.lessons() != null) return hit;
                log.warn("Ignoring inconsistent course detail cache entry");
            }
        } catch (JedisException unavailable) {
            log.warn("Course cache read failed: {}", unavailable.getClass().getSimpleName());
            return courses.detail(code);
        } catch (JsonProcessingException malformed) {
            log.warn("Ignoring malformed course detail cache entry");
        }

        var detail = courses.detail(code);
        try {
            client.setex(key, 60, mapper.writeValueAsString(detail));
        } catch (JedisException | JsonProcessingException failure) {
            log.warn("Course cache fill failed: {}", failure.getClass().getSimpleName());
        }
        return detail;
    }
}
