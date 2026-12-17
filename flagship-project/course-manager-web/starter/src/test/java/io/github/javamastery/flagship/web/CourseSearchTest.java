package io.github.javamastery.flagship.web;

import java.io.IOException;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Disabled("Implement sorted search with exact totals")
class CourseSearchTest {
    @Test
    void returnsExactTotalsAndPageBoundariesInBothDirections() throws IOException {
        var courses = mock(CourseRepository.class);
        var catalog = IntStream.range(0, 2406)
                .mapToObj(i -> new CourseData.Summary("C" + (10000 + i),
                        i % 2 == 0 ? "Catalog" : "Other", "BASICS")).toList();
        when(courses.list()).thenReturn(catalog.reversed());
        var matches = catalog.stream().filter(course -> course.title().equals("Catalog")).toList();
        try (var search = new CourseSearch(courses)) {
            for (var order : CourseSearch.Order.values()) {
                var expected = order == CourseSearch.Order.ASC ? matches : matches.reversed();
                for (int page : List.of(1, 2, 25, 26, Integer.MAX_VALUE)) {
                    var slice = expected.stream().skip((page - 1L) * 50).limit(50).toList();
                    assertEquals(new CourseData.Page(slice, page, 50, 1203),
                            search.page("catalog", order, page, 50));
                }
                assertEquals(new CourseData.Page(List.of(), 1, 10, 0), search.page("absent", order, 1, 10));
                assertEquals(new CourseData.Page(List.of(), 1, 10, 0), search.page("!!!", order, 1, 10));
            }
        }
    }
}
