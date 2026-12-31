package io.github.javamastery.exercises.contribution;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;

import static org.junit.jupiter.api.Assertions.*;

class PageCountsTest {
    @Test
    void returnsZeroForAnEmptyResult() {
        assertEquals(0, PageCounts.pages(0, 10));
    }

    @Test
    void roundsUpOnlyWhenThereIsARemainder() {
        assertEquals(2, PageCounts.pages(20, 10));
        assertEquals(3, PageCounts.pages(21, 10));
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> PageCounts.pages(-1, 10));
        assertThrows(IllegalArgumentException.class, () -> PageCounts.pages(1, 0));
    }

    @Disabled("Enable this regression to reproduce the boundary error, then fix PageCounts")
    @Test
    void roundsUpAtTheLargestTotalWithoutOverflow() {
        assertEquals(1_073_741_824, PageCounts.pages(Integer.MAX_VALUE, 2));
        assertEquals(Integer.MAX_VALUE, PageCounts.pages(Integer.MAX_VALUE, 1));
    }
}
