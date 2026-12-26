package io.github.javamastery.flagship.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses")
class CourseController {
    private final CourseService courses;
    private final CatalogClient details;
    private final CourseSearch search;
    private final ProgressStats stats;

    CourseController(CourseService courses, CatalogClient details, CourseSearch search, ProgressStats stats) {
        this.stats = stats;
        this.search = search;
        this.details = details;
        this.courses = courses;
    }

    @GetMapping
    List<CourseData.Summary> list() {
        return courses.list();
    }

    @GetMapping("/catalog/pages")
    CourseData.Page page(@RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
                         @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(50) int size,
                         @RequestParam(name = "q", defaultValue = "") @Size(max = 100) String keyword,
                         @RequestParam(name = "order", defaultValue = "ASC") CourseSearch.Order order) throws IOException {
        if (keyword.isBlank() && order == CourseSearch.Order.ASC) return courses.page(page, size);
        return search.page(keyword.strip(), order, page, size);
    }

    @GetMapping("/catalog/notices")
    List<ProgressStats.Notice> notices(Principal learner) {
        return stats.notices(learner == null ? "" : learner.getName());
    }

    @GetMapping("/{code}")
    ResponseEntity<CourseData.Detail> detail(@PathVariable("code") String code) {
        var result = details.find(code);
        var response = ResponseEntity.ok();
        if (result.degraded()) response.header("X-Catalog-Source", "local-fallback").header("Cache-Control", "no-store");
        return response.body(result.detail());
    }

    @GetMapping("/{code}/progress")
    CourseData.Progress progress(@PathVariable("code") String code, Principal learner) {
        return courses.progress(code, learner == null ? null : learner.getName());
    }

    @GetMapping("/{code}/stats")
    ProgressStats.Result stats(@PathVariable("code") String code, Principal learner) {
        return stats.read(code, learner == null ? "" : learner.getName());
    }

    @PostMapping("/{code}/stats/retry")
    ResponseEntity<Void> retry(@PathVariable("code") String code, @RequestParam("revision") UUID revision,
                               Principal learner) {
        boolean accepted = stats.retry(code, learner == null ? "" : learner.getName(), revision);
        return ResponseEntity.status(accepted ? HttpStatus.ACCEPTED : HttpStatus.CONFLICT).build();
    }

    @PutMapping("/{code}/lessons/{lessonId}/progress")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void completion(@PathVariable("code") String code, @PathVariable("lessonId") String lessonId,
                    @Valid @RequestBody Completion body, Principal learner) {
        courses.setCompletion(code, lessonId, body.completed(), learner == null ? null : learner.getName());
    }

    record Completion(@NotNull Boolean completed) {}
}
