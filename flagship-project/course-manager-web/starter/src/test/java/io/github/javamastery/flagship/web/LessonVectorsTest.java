package io.github.javamastery.flagship.web;

import java.io.IOException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete LessonAnswers and LessonVectors first")
class LessonVectorsTest {
    @Test
    void findsRewordedQuestionsWithoutChangingExactHits() throws IOException {
        try (var index = new LessonAnswers()) {
            var original = index.answer("数组下标");
            assertTrue(original.found());
            assertEquals(original, index.answer("数组索引从几开始"));
            var debug = index.answer("创建断点设置条件");
            assertTrue(debug.found());
            assertTrue(debug.text().contains("右键断点可以设置条件"));
            assertTrue(debug.source().path().endsWith("/08-debugging-with-intellij-idea.md"));
        }
    }

    @Test
    void partialOverlapDoesNotJustifyACitation() throws IOException {
        try (var index = new LessonAnswers()) {
            for (var phrase : new String[] {"数组索引烘焙面包", "数组下标从星际航行开始", "断点烘焙"}) {
                var answer = index.answer(phrase);
                assertFalse(answer.found(), phrase);
                assertNull(answer.source());
            }
        }
    }
}
