package io.github.javamastery.flagship.web;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Disabled("Complete CourseService before enabling these tests")
class CourseServiceTest {
    private final CourseRepository repository = mock(CourseRepository.class);
    private final CourseService service = new CourseService(repository);

    @Test
    void calculatesAWholePercentageAndNormalizesTheCourseCode() {
        stubCourse();
        when(repository.completedLessonIds("JAVA-CORE")).thenReturn(List.of("core-oop"));
        assertEquals(new CourseData.Progress("JAVA-CORE", 3, List.of("core-oop"), 33),
                service.progress(" java-core "));
    }

    @Test
    void onlyWritesCompletionForARealLessonInTheRequestedCourse() {
        stubCourse();
        assertThrows(CourseNotFoundException.class,
                () -> service.setCompletion("JAVA-CORE", "basics-methods", true));
        verify(repository, never()).setCompletion("JAVA-CORE", "basics-methods", true);
        service.setCompletion("java-core", " CORE-OOP ", true);
        verify(repository).setCompletion("JAVA-CORE", "core-oop", true);
    }

    private void stubCourse() {
        when(repository.find("JAVA-CORE")).thenReturn(Optional.of(
                new CourseData.Summary("JAVA-CORE", "Java Core", "CORE")));
        when(repository.lessons("JAVA-CORE")).thenReturn(List.of(
                new CourseData.Lesson("core-oop", "OOP", 60),
                new CourseData.Lesson("core-collections", "Collections", 75),
                new CourseData.Lesson("core-io-time", "I/O and time", 60)));
    }
}
