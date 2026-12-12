package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:course-manager-web-test"
})
@Disabled("Complete CourseService before enabling these tests")
class CourseManagerApiTest {
    private static final String COURSES = "/api/courses";
    private static final String BASICS = COURSES + "/JAVA-BASICS";
    private static final String PROGRESS = BASICS + "/progress";
    private static final String COMPLETION = BASICS + "/lessons/basics-variables/progress";

    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void resetProgress() {
        jdbc.update("DELETE FROM completed_lesson");
    }

    @Test
    void listsCoursesAndReturnsOrderedLessons() {
        var list = http.getForEntity(COURSES, JsonNode.class);
        assertEquals(HttpStatus.OK, list.getStatusCode());
        assertEquals(2, list.getBody().size());
        assertEquals("JAVA-BASICS", list.getBody().get(0).get("code").asText());

        var detail = http.getForEntity(COURSES + "/java-basics", JsonNode.class);
        assertEquals(HttpStatus.OK, detail.getStatusCode());
        var lessons = detail.getBody().get("lessons");
        assertEquals(2, lessons.size());
        assertEquals("basics-variables", lessons.get(0).get("id").asText());
        assertEquals(45, lessons.get(0).get("durationMinutes").asInt());
        assertEquals("basics-methods", lessons.get(1).get("id").asText());
    }

    @Test
    void savesAndClearsProgressIdempotentlyInTheDatabase() {
        assertEquals(0, progress(PROGRESS).get("completionPercent").asInt());
        assertEquals(HttpStatus.NO_CONTENT, put(COMPLETION, "{\"completed\":true}").getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT, put(COMPLETION, "{\"completed\":true}").getStatusCode());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM completed_lesson", Integer.class));
        var current = progress(PROGRESS);
        assertEquals(2, current.get("totalLessons").asInt());
        assertEquals(50, current.get("completionPercent").asInt());
        assertEquals("basics-variables", current.get("completedLessonIds").get(0).asText());
        assertEquals(0, progress(COURSES + "/JAVA-CORE/progress").get("completionPercent").asInt());

        assertEquals(HttpStatus.NO_CONTENT, put(COMPLETION, "{\"completed\":false}").getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT, put(COMPLETION, "{\"completed\":false}").getStatusCode());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM completed_lesson", Integer.class));
        assertEquals(0, progress(PROGRESS).get("completedLessonIds").size());
    }

    @Test
    void rejectsMissingCoursesAndLessonsFromOtherCourses() {
        var course = http.getForEntity(COURSES + "/UNKNOWN", JsonNode.class);
        assertEquals(HttpStatus.NOT_FOUND, course.getStatusCode());
        assertEquals("not_found", course.getBody().get("code").asText());
        var lesson = put(BASICS + "/lessons/core-oop/progress", "{\"completed\":true}");
        assertEquals(HttpStatus.NOT_FOUND, lesson.getStatusCode());
        assertEquals("not_found", lesson.getBody().get("code").asText());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM completed_lesson", Integer.class));
    }

    @Test
    void rejectsMissingMalformedAndCoercedCompletionWithoutWriting() {
        for (String invalid : new String[]{"{}", "{\"completed\":null}", "{\"completed\":\"true\"}",
                "{\"completed\":1}", "{"}) {
            var response = put(COMPLETION, invalid);
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertEquals("invalid_request", response.getBody().get("code").asText());
        }
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM completed_lesson", Integer.class));
    }

    private JsonNode progress(String url) {
        var response = http.getForEntity(url, JsonNode.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        return response.getBody();
    }

    private ResponseEntity<JsonNode> put(String url, String json) {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return http.exchange(url, HttpMethod.PUT, new HttpEntity<>(json, headers), JsonNode.class);
    }
}
