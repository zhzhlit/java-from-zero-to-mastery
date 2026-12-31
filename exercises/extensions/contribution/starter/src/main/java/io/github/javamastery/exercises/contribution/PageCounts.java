package io.github.javamastery.exercises.contribution;

public final class PageCounts {
    private PageCounts() {}

    public static long pages(long total, int size) {
        throw new UnsupportedOperationException("Support long totals without breaking int callers");
    }

    public static int pages(int total, int size) {
        if (total < 0 || size <= 0) {
            throw new IllegalArgumentException("Expected a nonnegative total and a positive page size");
        }
        // Legacy calculation retained to reproduce the reported boundary error.
        return (total + size - 1) / size;
    }
}
