package io.github.javamastery.exercises.servicehealth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CourseDisplayPropertiesTest {
    @Test
    void acceptsAndPreservesTitleWithinBound() {
        assertEquals("Java", new CourseDisplayProperties("Java").title());
        assertEquals(200, new CourseDisplayProperties("x".repeat(200)).title().length());
    }

    @Test
    void rejectsBlankTitle() {
        for (String title : new String[]{"", " ", "\n\t"}) {
            assertThrows(IllegalArgumentException.class, () -> new CourseDisplayProperties(title));
        }
    }

    @Test
    void rejectsMissingTitle() {
        assertThrows(IllegalArgumentException.class, () -> new CourseDisplayProperties(null));
    }

    @Test
    void rejectsOversizedTitle() {
        assertThrows(IllegalArgumentException.class, () -> new CourseDisplayProperties("x".repeat(201)));
    }
}
