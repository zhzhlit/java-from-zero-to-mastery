package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ClassPathResource;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Implement LessonAnswers.answer")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:lesson-answers", "course.stats.enabled=false",
        "course.login.enabled=true", "course.alice.password=first-test", "course.bob.password=second-test"
})
class LessonAnswersTest {
    private static final String URL = "/api/courses/catalog/answers?q={question}";
    @Autowired TestRestTemplate http;

    @Test
    void anonymousReaderCanVerifyTheExactSourceLine() throws IOException {
        var answer = http.getForObject(URL, JsonNode.class, "数组下标");
        assertTrue(answer.path("found").asBoolean());
        var source = answer.path("source");
        assertEquals("数组", source.path("lesson").asText());
        assertEquals("下标、长度与遍历", source.path("section").asText());
        assertEquals("docs/zh-CN/guide/01-getting-started/06-arrays.md", source.path("path").asText());
        var lines = new ClassPathResource("lessons/06-arrays.md")
                .getContentAsString(StandardCharsets.UTF_8).lines().toList();
        assertEquals(lines.get(source.path("line").asInt() - 1), answer.path("text").asText());
        assertTrue(answer.path("text").asText().contains("length - 1"));
    }

    @Test
    void acceptsSimpleQuestionForms() {
        var answer = http.getForObject(URL, JsonNode.class, "什么是值传递？");
        assertTrue(answer.path("found").asBoolean());
        assertTrue(answer.path("text").asText().contains("引用值"));
    }

    @Test
    void inlineCodeInExplanatoryTextIsSearchable() {
        var answer = http.getForObject(URL, JsonNode.class, "System.out.println");
        assertTrue(answer.path("found").asBoolean());
        assertTrue(answer.path("text").asText().contains("`System.out.println`"));
    }

    @Test
    void unknownTopicCodeAndPunctuationHaveNoCitation() {
        for (String question : new String[] {"星际航行", "System.out.println(scores[index])", "？？？"}) {
            var answer = http.getForObject(URL, JsonNode.class, question);
            assertFalse(answer.path("found").asBoolean(), question);
            assertTrue(answer.path("source").isNull());
            assertTrue(answer.path("text").asText().contains("未找到"));
        }
    }

    @Test
    void invalidLengthIsRejected() {
        for (String question : new String[] {"  ", "a".repeat(101)}) {
            assertEquals(400, http.getForEntity(URL, String.class, question).getStatusCode().value());
        }
    }
}
