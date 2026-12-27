package io.github.javamastery.flagship.web;

import java.io.IOException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete LessonAnswers and LessonEvaluation first")
class LessonEvaluationTest {
    @Test
    void reportEachQuestionAndProtectKnownAnswers() throws IOException {
        int hits = 0, covered = 0, cited = 0, rejected = 0, expected = 0;
        try (var index = new LessonAnswers()) {
            for (var example : LessonEvaluation.QUESTIONS) {
                var answer = index.answer(example.question());
                var score = LessonEvaluation.score(example, answer);
                System.out.printf("%s found=%s %s%n", example.question(), answer.found(), score);
                if (example.file() == null) {
                    if (score.covered() && score.cited()) rejected++;
                } else {
                    expected++;
                    if (answer.found()) hits++;
                    if (score.covered()) covered++;
                    if (score.cited()) cited++;
                }
                if (!example.exploratory() || answer.found()) {
                    assertEquals(new LessonEvaluation.Score(true, true), score, example.question());
                }
            }
        }
        System.out.printf("hits=%d/%d covered=%d/%d cited=%d/%d rejected=%d/%d%n",
                hits, expected, covered, expected, cited, expected, rejected, LessonEvaluation.QUESTIONS.size() - expected);
    }

    @Test
    void keyPointsAndEvidenceAreIndependent() throws IOException {
        var example = LessonEvaluation.QUESTIONS.getFirst();
        try (var index = new LessonAnswers()) {
            var answer = index.answer(example.question());
            var source = answer.source();
            var wrongLine = new LessonAnswers.Source(source.lesson(), source.section(), source.path(), 0);
            assertEquals(new LessonEvaluation.Score(true, false), LessonEvaluation.score(example,
                    new LessonAnswers.Answer(true, answer.text(), wrongLine)));
            assertEquals(new LessonEvaluation.Score(false, true), LessonEvaluation.score(
                    new LessonEvaluation.Example(example.question(), example.file(), false, "越界异常"), answer));
            assertEquals(new LessonEvaluation.Score(true, false), LessonEvaluation.score(
                    new LessonEvaluation.Example("星际航行", null, false), new LessonAnswers.Answer(false, "未找到", source)));
        }
    }
}
