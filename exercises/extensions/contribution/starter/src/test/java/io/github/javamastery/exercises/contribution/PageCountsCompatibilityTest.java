package io.github.javamastery.exercises.contribution;

import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;

import static org.junit.jupiter.api.Assertions.*;

@Disabled("Complete the pagination fix and long overload first")
class PageCountsCompatibilityTest {
    @Test
    void originalIntEntryPointKeepsItsSignatureAndBehavior() throws Exception {
        IntBinaryOperator legacy = PageCounts::pages;
        assertEquals(int.class, PageCounts.class.getMethod("pages", int.class, int.class).getReturnType());
        assertEquals(0, legacy.applyAsInt(0, 5));
        assertEquals(3, legacy.applyAsInt(21, 10));
        assertEquals(1_073_741_824, legacy.applyAsInt(Integer.MAX_VALUE, 2));
    }

    @Test
    void supportsResultsLargerThanIntAndRoundsUpAtLongLimit() {
        assertEquals(0L, PageCounts.pages(0L, 2));
        assertEquals(2_147_483_648L, PageCounts.pages(2_147_483_648L, 1));
        assertEquals(4_611_686_018_427_387_904L, PageCounts.pages(Long.MAX_VALUE, 2));
        assertEquals(Long.MAX_VALUE, PageCounts.pages(Long.MAX_VALUE, 1));
    }

    @Test
    void bothEntryPointsRejectInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> PageCounts.pages(-1, 2));
        assertThrows(IllegalArgumentException.class, () -> PageCounts.pages(-1L, 2));
        assertThrows(IllegalArgumentException.class, () -> PageCounts.pages(1, 0));
        assertThrows(IllegalArgumentException.class, () -> PageCounts.pages(1L, 0));
    }
}
