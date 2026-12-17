package io.github.javamastery.flagship.web;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Disabled("Implement ProgressStats.refreshPending")
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:stats-test", "course.stats.enabled=false"})
class ProgressStatsTest {
    private static final String CODE = "JAVA-BASICS";
    @Autowired JdbcTemplate jdbc;
    @Autowired CourseRepository courses;
    @Autowired ProgressStats stats;

    @BeforeEach
    void clear() {
        jdbc.update("DELETE FROM progress_stats");
        jdbc.update("DELETE FROM completed_lesson");
        jdbc.update("DELETE FROM learner_completion");
    }

    @Test
    void mergesDuplicatesAndRecomputesFromCurrentProgress() {
        courses.setCompletion(CODE, "basics-variables", true, "alice");
        courses.setCompletion(CODE, "basics-variables", true, "alice");
        courses.setCompletion(CODE, "basics-methods", true, null);
        assertEquals(new ProgressStats.Result("PENDING", 0, null, null), stats.read(CODE, "alice"));
        stats.refreshPending();
        stats.refreshPending();
        assertEquals(new ProgressStats.Result("READY", 0, 1, 45L), stats.read(CODE, "alice"));
        assertEquals(new ProgressStats.Result("READY", 0, 1, 60L), stats.read(CODE, ""));
        assertEquals(new ProgressStats.Result("READY", 0, 0, 0L), stats.read(CODE, "bob"));
        courses.setCompletion(CODE, "basics-variables", false, "alice");
        stats.refreshPending();
        assertEquals(0L, stats.read(CODE, "alice").completedMinutes());
    }

    @Test
    void onlyFirstObservedCompletionNotifiesItsOwner() {
        courses.setCompletion(CODE, "basics-variables", true, "alice");
        stats.refreshPending();
        assertTrue(stats.notices("alice").isEmpty());
        courses.setCompletion(CODE, "basics-methods", true, "alice");
        assertTrue(stats.notices("alice").isEmpty());
        stats.refreshPending();
        var first = stats.notices("alice");
        assertEquals(List.of(CODE), first.stream().map(ProgressStats.Notice::courseCode).toList());
        assertNotNull(first.getFirst().notifiedAt());
        assertTrue(stats.notices("bob").isEmpty());
        assertTrue(stats.notices("").isEmpty());
        courses.setCompletion(CODE, "basics-methods", false, "alice");
        stats.refreshPending();
        assertEquals(first, stats.notices("alice"));
        courses.setCompletion(CODE, "basics-methods", true, "alice");
        stats.refreshPending();
        stats.refreshPending();
        assertEquals(first, stats.notices("alice"));
    }

    @Test
    void supersededCompletionCannotNotify() {
        courses.setCompletion(CODE, "basics-variables", true, null);
        courses.setCompletion(CODE, "basics-methods", true, null);
        var concurrent = mock(CourseRepository.class);
        when(concurrent.completedLessonIds(CODE, null)).thenReturn(courses.completedLessonIds(CODE, null));
        when(concurrent.lessons(CODE)).thenAnswer(call -> {
            courses.setCompletion(CODE, "basics-methods", false, null);
            return courses.lessons(CODE);
        });
        new ProgressStats(jdbc, concurrent).refreshPending();
        assertTrue(stats.notices("").isEmpty());
        stats.refreshPending();
        assertTrue(stats.notices("").isEmpty());
    }

    @Test
    void failedProgressWriteRollsBackJob() {
        assertThrows(DataIntegrityViolationException.class,
                () -> courses.setCompletion(CODE, "not-a-lesson", true, null));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM progress_stats", Integer.class));
    }

    @Test
    void oldWorkerCannotOverwriteNewRevision() {
        courses.setCompletion(CODE, "basics-variables", true, null);
        var concurrent = mock(CourseRepository.class);
        when(concurrent.completedLessonIds(CODE, null)).thenAnswer(call -> {
            courses.setCompletion(CODE, "basics-methods", true, null);
            return List.of("basics-variables");
        });
        new ProgressStats(jdbc, concurrent).refreshPending();
        assertEquals("PENDING", stats.read(CODE, "").state());
        stats.refreshPending();
        assertEquals(new ProgressStats.Result("READY", 0, 2, 105L), stats.read(CODE, ""));
    }

    @Test
    void retriesStopAfterThreeFailuresAndNewWriteRestartsJob() {
        courses.setCompletion(CODE, "basics-variables", true, "alice");
        var failing = mock(CourseRepository.class);
        when(failing.completedLessonIds(CODE, "alice")).thenThrow(new DataIntegrityViolationException("test"));
        var worker = new ProgressStats(jdbc, failing);
        worker.refreshPending();
        assertEquals(new ProgressStats.Result("PENDING", 1, null, null), stats.read(CODE, "alice"));
        worker.refreshPending();
        worker.refreshPending();
        worker.refreshPending();
        verify(failing, times(3)).completedLessonIds(CODE, "alice");
        assertEquals(new ProgressStats.Result("FAILED", 3, null, null), stats.read(CODE, "alice"));
        courses.setCompletion(CODE, "basics-variables", true, "alice");
        stats.refreshPending();
        assertEquals(new ProgressStats.Result("READY", 0, 1, 45L), stats.read(CODE, "alice"));
    }
}
