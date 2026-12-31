package io.github.javamastery.exercises.contribution;

public final class PageCounts {
    private PageCounts() {}

    public static int pages(int total, int size) {
        // Keep the original JVM descriptor; valid int inputs produce at most total pages.
        return Math.toIntExact(pages((long) total, size));
    }

    public static long pages(long total, int size) {
        if (total < 0 || size <= 0) {
            throw new IllegalArgumentException("Expected a nonnegative total and a positive page size");
        }
        // Round up without adding page size to a potentially maximal total.
        return total / size + (total % size == 0 ? 0 : 1);
    }
}
