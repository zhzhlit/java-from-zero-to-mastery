package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.exceptions.JedisConnectionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@Disabled("Implement CourseDetailCache.find")
class CourseDetailCacheTest {
    private static final String KEY = "test:detail:v1:JAVA-CORE";
    private final ObjectMapper mapper = new ObjectMapper();
    private final CourseService courses = mock(CourseService.class);
    private final JedisPooled redis = mock(JedisPooled.class);
    private final CourseDetailCache cache = new CourseDetailCache(courses, Optional.of(redis), mapper, "test");
    private final CourseData.Detail detail = new CourseData.Detail("JAVA-CORE", "Core", "CORE",
            List.of(new CourseData.Lesson("core-oop", "OOP", 60)));

    @Test
    void normalizedMissFillsOnceAndHitAvoidsDatabase() throws Exception {
        String json = mapper.writeValueAsString(detail);
        when(redis.get(KEY)).thenReturn(null, json);
        when(courses.detail("JAVA-CORE")).thenReturn(detail);
        assertEquals(detail, cache.find(" java-core "));
        assertEquals(detail, cache.find("JAVA-CORE"));
        verify(courses).detail("JAVA-CORE");
        verify(redis).setex(KEY, 60, json);
    }

    @Test
    void concurrentMissSharesOneLoadWithoutBlockingOtherCourses() throws Exception {
        exerciseOverlap(false);
    }

    @Test
    void concurrentFailureKeepsNotFoundAndAllowsRetry() throws Exception {
        exerciseOverlap(true);
    }

    private void exerciseOverlap(boolean missing) throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        when(courses.detail("JAVA-CORE")).thenAnswer(call -> {
            entered.countDown();
            assertTrue(release.await(10, TimeUnit.SECONDS));
            if (missing) throw new CourseNotFoundException("Course not found");
            return detail;
        }).thenReturn(detail);
        var other = new CourseData.Detail("OTHER", "Other", "CORE", List.of());
        when(courses.detail("OTHER")).thenReturn(other);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var leader = executor.submit(() -> cache.find(" java-core "));
            var follower = new FutureTask<>(() -> cache.find("JAVA-CORE"));
            try {
                assertTrue(entered.await(3, TimeUnit.SECONDS));
                var thread = Thread.startVirtualThread(follower);
                await().atMost(3, TimeUnit.SECONDS).until(() -> thread.getState() == Thread.State.WAITING);
                assertEquals(other, executor.submit(() -> cache.find("OTHER")).get(3, TimeUnit.SECONDS));
            } finally {
                release.countDown();
            }
            for (var result : List.of(leader, follower)) {
                if (missing) {
                    var failure = assertThrows(ExecutionException.class, () -> result.get(3, TimeUnit.SECONDS));
                    assertInstanceOf(CourseNotFoundException.class, failure.getCause());
                } else {
                    assertEquals(detail, result.get(3, TimeUnit.SECONDS));
                }
            }
        }
        verify(redis).get(KEY);
        verify(courses).detail("JAVA-CORE");
        verify(redis, times(missing ? 0 : 1)).setex(KEY, 60, mapper.writeValueAsString(detail));
        assertEquals(detail, cache.find("JAVA-CORE"));
        verify(courses, times(2)).detail("JAVA-CORE");
    }

    @Test
    void missingCourseDoesNotCreateAnEntry() {
        when(courses.detail("UNKNOWN")).thenThrow(new CourseNotFoundException("Course not found"));
        assertThrows(CourseNotFoundException.class, () -> cache.find("unknown"));
        verify(redis, never()).setex(anyString(), anyLong(), anyString());
    }

    @Test
    void readFailureFallsBackWithoutRetryingRedis() {
        when(redis.get(KEY)).thenThrow(new JedisConnectionException("offline"));
        when(courses.detail("JAVA-CORE")).thenReturn(detail);
        assertEquals(detail, cache.find("JAVA-CORE"));
        verify(redis, never()).setex(anyString(), anyLong(), anyString());
    }

    @Test
    void corruptOrMismatchedEntryCannotReplaceDatabaseResultEvenIfRefillFails() {
        when(redis.get(KEY)).thenReturn("{", "{\"code\":\"OTHER\",\"lessons\":[]}");
        when(redis.setex(eq(KEY), eq(60L), anyString())).thenThrow(new JedisConnectionException("offline"));
        when(courses.detail("JAVA-CORE")).thenReturn(detail);
        assertEquals(detail, cache.find("JAVA-CORE"));
        assertEquals(detail, cache.find("JAVA-CORE"));
        verify(courses, times(2)).detail("JAVA-CORE");
        verify(redis, times(2)).setex(eq(KEY), eq(60L), anyString());
    }
}
