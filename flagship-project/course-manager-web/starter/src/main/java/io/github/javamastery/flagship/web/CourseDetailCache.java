package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import redis.clients.jedis.JedisPooled;

@Component
class CourseDetailCache {
    private final CourseService courses;
    private final Optional<JedisPooled> redis;
    private final ObjectMapper mapper;
    private final String prefix;

    CourseDetailCache(CourseService courses, Optional<JedisPooled> redis, ObjectMapper mapper,
                      @Value("${course.cache.namespace:${spring.application.name}}") String namespace) {
        this.courses = courses;
        this.redis = redis;
        this.mapper = mapper;
        this.prefix = namespace + ":detail:v1:";
    }

    CourseData.Detail find(String input) {
        if (redis.isEmpty()) return courses.detail(input);
        throw new UnsupportedOperationException("Share one cache-aside load per normalized course until it finishes");
    }
}
